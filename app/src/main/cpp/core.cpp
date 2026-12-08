/*
* Created by blueskybone on 2023/1/27.
*/
#include "core.h"

namespace arkscreen {
    inline uchar Bin(size_t color, size_t thresh, threshType type) {
        if ((color > thresh && type == THRESH_BINARY)
            || (color > thresh && type == THRESH_BINARY_INV))
            return 255;
        else return 0;
    }

    void Threshold(Bitmap8 &src, Bitmap8 &dst,
                   size_t thresh, threshType type) {
        size_t dst_width = src.cols, dst_height = src.rows;

        dst.release();
        dst.create(dst_width, dst_height);

        for (size_t i = 0; i < dst_height; i++) {
            for (size_t j = 0; j < dst_width; j++) {
                *(dst.at(i, j)) = Bin(*(dst.at(i, j)), thresh, type);
            }
        }
    }

    // 速度更快，但精度较低。
    void ResizeNearest(Bitmap8 &src, Bitmap8 &dst, Size size) {
        size_t src_x = 0, src_y = 0;
        size_t dst_width = size.width, dst_height = size.height;
        size_t src_width = src.cols, src_height = src.rows;

        dst.release();
        dst.create(dst_width, dst_height);
        for (size_t i = 0; i < dst_height; i++) {
            for (size_t j = 0; j < dst_width; j++) {
                src_x = j * src_width / dst_width;
                src_y = i * src_height / dst_height;
                *(dst.at(i, j)) = *(src.at(src_y, src_x));
            }
        }
    }


    // 精度更高。
    void ResizeLiner(Bitmap8 &src, Bitmap8 &dst, Size size) {

        if (!src.data || !src.cols || !src.rows || !size.width || !size.height) {
            throw std::invalid_argument("Invalid resize");
        }

        double src_x , src_y;
        double dst_width = size.width, dst_height = size.height;
        double src_width = src.cols, src_height = src.rows;

        dst.release();
        dst.create(size.width, size.height);

        for (size_t i = 0; i < dst_height; i++) {
            for (size_t j = 0; j < dst_width; j++) {
                src_x = (j + 0.5) * src_width / dst_width - 0.5;
                src_y = (i + 0.5) * src_height / dst_height - 0.5;
                if (src_x < 0) src_x = 0;
                if (src_y < 0) src_y = 0;
                double src_x_1 = floor(src_x);
                double src_x_2 = src_x_1 + 1;
                double src_y_1 = floor(src_y);
                double src_y_2 = src_y_1 + 1;
                const size_t x1 = static_cast<size_t>(src_x_1), y1 = static_cast<size_t>(src_y_1);
                const size_t x2 = std::min(x1 + 1, src.cols - 1), y2 = std::min(y1 + 1, src.rows - 1);
                size_t px = (src_x_2 - src_x) * (src_y_2 - src_y) * (*(src.at(y1, x1))) +
                            (src_x - src_x_1) * (src_y - src_y_1) * (*(src.at(y2, x2))) +
                            (src_x_2 - src_x) * (src_y - src_y_1) * (*(src.at(y2, x1))) +
                            (src_x - src_x_1) * (src_y_2 - src_y) * (*(src.at(y1, x2)));
                *(dst.at(i, j)) = Bin(px, 127, THRESH_BINARY);
            }
        }
    }
    size_t DifferImage(const uchar *reference, const uchar *sample, size_t width, size_t height) {
        // Align the white lettering inside the detected button before comparing strokes.
        auto center = [&](const uchar *image) {
            size_t count = 0, sumX = 0, sumY = 0;
            for (size_t y = 0; y < height; ++y) {
                for (size_t x = 0; x < width; ++x) {
                    if (image[y * width + x]) {
                        ++count;
                        sumX += x;
                        sumY += y;
                    }
                }
            }
            return std::make_pair(double(sumX) / std::max(size_t(1), count),
                                  double(sumY) / std::max(size_t(1), count));
        };
        const auto expected = center(reference), actual = center(sample);
        const long dx = std::max(-5L, std::min(5L, std::lround(actual.first - expected.first)));
        const long dy = std::max(-3L, std::min(3L, std::lround(actual.second - expected.second)));
        size_t direct = 0, aligned = 0;
        for (size_t y = 0; y < height; ++y) {
            for (size_t x = 0; x < width; ++x) {
                const size_t index = y * width + x;
                const long sx = static_cast<long>(x) + dx, sy = static_cast<long>(y) + dy;
                const uchar shifted = sx >= 0 && sy >= 0 && size_t(sx) < width && size_t(sy) < height
                        ? sample[size_t(sy) * width + size_t(sx)] : 0;
                direct += reference[index] != sample[index];
                aligned += reference[index] != shifted;
            }
        }
        return std::min(direct, aligned);
    }

    void
    AndroidBitmapToBitmap(Bitmap8 &dst_bitmap, AndroidBitmapInfo &src_info, uint32_t *src_data) {
        size_t cols = src_info.width;
        size_t rows = src_info.height;
        dst_bitmap.release();
        dst_bitmap.create(cols, rows);

        uchar *data_dst_ptr = dst_bitmap.data_start;
        uint32_t *data_src_ptr = src_data;

        uint src_color;
        uint red, green, blue;
        uchar dst_color;
        for (size_t i = 0; i < cols * rows; i++) {
            data_src_ptr = reinterpret_cast<uint32_t *>(reinterpret_cast<uchar *>(src_data) + (i / cols) * src_info.stride) + i % cols;
            src_color = *data_src_ptr;
            red = (src_color & 0x00ff0000) >> 16;
            green = (src_color & 0x0000ff00) >> 8;
            blue = src_color & 0x000000ff;
            // OpenCV 按 BGR 顺序转换为灰度。
            src_color = (uint) (red * 0.114 + green * 0.587 + blue * 0.299);
            //src_color = (uint) (red * 0.299 + green * 0.587 + blue * 0.114);
            if (src_color <= 120) {
                dst_color = 0;
            } else {
                dst_color = 255;
            }
            *data_dst_ptr = dst_color;
            data_src_ptr++;
            data_dst_ptr++;
        }
    }
}
