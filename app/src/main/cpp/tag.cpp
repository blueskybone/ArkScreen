/*
* Created by blueskybone on 2023/1/27.
*/
#include "core.h"

#define DIRECT_MAX 8
#define KERNEL_DIRECT 7
#define BG_COLOR 0xff // TODO：确认识别效果后改为黑色背景。
#define THRESHOLD 250
#define MIN_HEIGHT 20
#define MIN_WIDTH 100

namespace arkscreen {
    const int direction[DIRECT_MAX][2] =
            {{-1, -1},
             {0,  -1},
             {1,  -1},
             {1,  0},
             {1,  1},
             {0,  1},
             {-1, 1},
             {-1, 0}};

    /*
    * Don't change tags' order in tag_en and tag_cn.
    * 顺序必须与 target_std.dat 中的数据保持一致。
    * */
    const char tag_en[TAG_NUM][20] =
            {"medic", "supporter", "caster", "guard",
             "vanguard", "defender", "sniper", "specialist",
             "top-ope", "sen-ope", "starter", "melee",
             "ranged", "dps", "robot", "defense",
             "survival", "healing", "dp-recovery", "aoe",
             "slow", "support", "fast-redeploy", "debuff",
             "shift", "nuker", "summon", "crowed-control","elemental"};

//    const char tag_cn[TAG_NUM][20] =
//            {"医疗干员", "辅助干员", "术师干员", "近卫干员", "先锋干员",
//             "重装干员", "狙击干员", "特种干员", "高级资深干员", "资深干员", "新手", "近战位",
//             "远程位", "输出", "支援机械", "防护", "生存", "治疗", "费用回复", "群攻",
//             "减速", "支援", "快速复活", "削弱", "位移", "爆发", "召唤", "控场","元素"};


    void tag::CutTagBorder(Bitmap8 &src, Bitmap8 &dst, size_t num) {
        if (!src.data || !src.rows || !src.cols) throw std::invalid_argument("Empty tag");
        bool bottomFound = false, rightFound = false;
        Rect rc;
        rc.x = 0, rc.y = 0, rc.width = src.cols, rc.height = src.rows;
        size_t rows = src.rows;
        size_t cols = src.cols;
        size_t row, col;
        // 上边界
        for (row = 0; row < rows; row++) {
            int sum = 0;
            for (col = 0; col < cols; col++) {
                if (*(src.at(row, col)) == 0)
                    sum++;
            }
            if (sum * 2 > cols) {
                rc.y = row;
                break;
            }
        }
        // 下边界
        for (row = rows; row-- > 0;) {
            int sum = 0;
            for (col = 0; col < cols; col++) {
                if (*(src.at(row, col)) == 0)
                    sum++;
            }
            if (sum * 3 > cols) {
                bottomFound = true;
                if (row < rc.y) throw std::invalid_argument("Invalid bounds");
                rc.height = rc.height - rows + 1 + row - rc.y;
                break;
            }
        }
        // 左边界
        for (col = 0; col < cols; col++) {
            int sum = 0;
            for (row = 0; row < rows; row++) {
                if (*(src.at(row, col)) == 0)
                    sum++;
            }
            if (sum * 2 > rows) {
                rc.x = col;
                break;
            }
        }
        // 右边界
        for (col = cols; col-- > 0;) {
            int sum = 0;
            for (row = 0; row < rows; row++) {
                if (*(src.at(row, col)) == 0)
                    sum++;
            }
            if (sum * 2 > rows) {
                rightFound = true;
                if (col < rc.x) throw std::invalid_argument("Invalid bounds");
                rc.width = rc.width - cols + 1 + col - rc.x;
                break;
            }
        }
        if (!bottomFound || !rightFound || num >= rc.height) throw std::invalid_argument("Invalid crop height");
        rc.height -= num;
        src.copyRectTo(dst, rc);
    }

    void tag::FindOneContourMoore(Bitmap8 &src, Point startPoint, int direct,
                                  std::vector<Point> &contours) {
        Point point_iter = startPoint;
        int direct_iter = direct;
        contours.emplace_back(startPoint);
        do {
            for (int i = 0; i < DIRECT_MAX; i++) {
                direct_iter = (direct_iter + 1) % DIRECT_MAX;
                size_t x = point_iter.x + direction[direct_iter][0];
                size_t y = point_iter.y + direction[direct_iter][1];
                uchar color = *(src.at(y, x));
                if (color == 0) {
                    contours.emplace_back(x, y);
                    point_iter.x = x;
                    point_iter.y = y;
                    direct_iter = (direct_iter + DIRECT_MAX - 3) % DIRECT_MAX;
                    break;
                }
            }
        } while (!point_iter.equals(startPoint));
    }

    void tag::FindAllOuterRect(Bitmap8 &src, std::vector<Rect> &rectList) {
        uchar *data_ptr_work;
        uchar *data_ptr_follow;
        size_t cnt = 1;

        std::vector<Point> contours;

        data_ptr_work = src.data_start + 1;
        data_ptr_follow = src.data_start;

        while (data_ptr_work != src.data_end) {
            /*
            src_img have padding using background at least 1 pixel, it doesn't matter
            even if data_ptr_work & data_ptr_follow aren't at the same line.
            */
            uchar ch1 = *data_ptr_work;
            uchar ch2 = *data_ptr_follow;

            if (ch1 == 0 && ch2 == 255) // start point
            {
                size_t row = cnt / src.cols;
                size_t col = cnt % src.cols;

                FindOneContourMoore(src, Point(col, row), KERNEL_DIRECT, contours);
                Rect rect = BoundingRect(contours);
                src.fillRect(rect, BG_COLOR);
                if (contours.size() > THRESHOLD &&
                    rect.width > MIN_WIDTH &&
                    rect.height > MIN_HEIGHT) {
                    rect.x -= BORDER_LEFT;
                    rect.y -= BORDER_TOP;
                    rectList.emplace_back(rect);
                }
                contours.clear();
            }
            data_ptr_work++;
            data_ptr_follow++;
            cnt++;
        }
    }

    Rect tag::BoundingRect(std::vector<Point> &contours) {
        size_t min_x = INT_MAX;
        size_t min_y = INT_MAX;
        size_t max_x = 0;
        size_t max_y = 0;
        for (auto &contour: contours) {
            Point point = Point(contour.x, contour.y);
            if (point.x < min_x) {
                min_x = point.x;
            }
            if (point.x > max_x) {
                max_x = point.x;
            }
            if (point.y < min_y) {
                min_y = point.y;
            }
            if (point.y > max_y) {
                max_y = point.y;
            }
        }
        Rect rect(min_x, min_y, max_x - min_x + 1, max_y - min_y + 1);
        return rect;
    }

    const char *tag::GetTagText(Bitmap8 &img_tag, Bitmap8 &img_resize, FILE *fp) {
        size_t min = std::numeric_limits<size_t>::max();
        size_t final_num = 0;


        for (int i = 0; i < TAG_NUM; i++) {
            int num = 30;
            int rows = 0;
            int cols = 0;

            if (fread(&num, sizeof(int), 1, fp) != 1 ||
                fread(&rows, sizeof(int), 1, fp) != 1 ||
                fread(&cols, sizeof(int), 1, fp) != 1 ||
                num < 0 || num >= TAG_NUM || rows <= 0 || cols <= 0 ||
                static_cast<size_t>(cols) > std::numeric_limits<size_t>::max() / rows) {
                throw std::runtime_error("Invalid template header");
            }
            const size_t pixelCount = static_cast<size_t>(cols) * rows;
            const long start = ftell(fp);
            if (start < 0 || fseek(fp, 0, SEEK_END) != 0) throw std::runtime_error("Template seek failed");
            const long end = ftell(fp);
            if (end < start || pixelCount > static_cast<size_t>(end - start) || fseek(fp, start, SEEK_SET) != 0) {
                throw std::runtime_error("Truncated template");
            }
            std::vector<uchar> pixels(pixelCount);
            if (fread(pixels.data(), 1, pixelCount, fp) != pixelCount) throw std::runtime_error("Template read failed");
            ResizeLiner(img_tag, img_resize, Size(cols, rows));
            uchar *stdData_temp = pixels.data();
            size_t val = DifferImage(stdData_temp, img_resize.data_start, cols, rows);

            if (val < min) {
                min = val;
                final_num = num;
            }
            img_resize.release();

        }
        return tag_en[final_num];
    }
}
