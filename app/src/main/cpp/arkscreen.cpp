/*
* Created by blueskybone on 2023/1/27.
*/

#include <jni.h>
#include <string>
#include <cstdio>
#include <android/bitmap.h>
#include <vector>
#include <algorithm>
#include "core.h"

using namespace std;
#ifndef _Included_com_blueskybone_arkscreen_platform_recruit_ocr_ImageProcessor_getTagText
#ifdef __cplusplus
extern "C"
{
#endif
/*
* Class:     com_blueskybone_arkscreen_platform_recruit_ocr_ImageProcessor_getTagText
* Method:    getTagText
* Signature: (Landroid/graphics/Bitmap;)[Ljava/lang/String;
*/
extern "C"
JNIEXPORT jstring
Java_com_blueskybone_arkscreen_platform_recruit_ocr_ImageProcessor_getTagText(JNIEnv *env,
                                                                         jobject clazz,
                                                                         jobject jBitmap,
                                                                         jstring jDataPath,
                                                                         jint jNum) {
    if (!jBitmap || !jDataPath || jNum < 0) return env->NewStringUTF("WRONG,invalid input");
    const char *filePath = nullptr;
    FILE *fp = nullptr;
    int result;
    string bitmapReadErr;
    AndroidBitmapInfo sourceInfo;
    result = AndroidBitmap_getInfo(env, jBitmap, &sourceInfo);
    if (result < 0) {
        bitmapReadErr = "WRONG,get bitmap info failed.";
        return env->NewStringUTF(bitmapReadErr.c_str());
    }
    if (sourceInfo.format != ANDROID_BITMAP_FORMAT_RGBA_8888) {
        bitmapReadErr = "WRONG,get bitmap wrong format.";
        return env->NewStringUTF(bitmapReadErr.c_str());
    }
    uint32_t *sourceData;// ARGB
    result = AndroidBitmap_lockPixels(env, jBitmap, (void **) &sourceData);
    if (result < 0) {
        bitmapReadErr = "WRONG,get bitmap wrong format.";
        return env->NewStringUTF(bitmapReadErr.c_str());
    }
    bool pixelsLocked = true;

    try{
        arkscreen::Bitmap8 bitmap;
        arkscreen::AndroidBitmapToBitmap(bitmap, sourceInfo, sourceData);
        arkscreen::Bitmap8 n_bitmap;
        bitmap.copyMakeBorderTo(n_bitmap, BORDER_TOP, BORDER_BOTTOM, BORDER_LEFT, BORDER_RIGHT,
                                BG_COLOR);

        std::vector <arkscreen::Rect> rectList;
        arkscreen::tag::FindAllOuterRect(n_bitmap, rectList);
        n_bitmap.release();
        if (rectList.size() != 5) {
            bitmap.release();
            AndroidBitmap_unlockPixels(env, jBitmap);
            pixelsLocked = false;
            string getTagsWrong = "NONE,rect_count=" + to_string(rectList.size());
            return env->NewStringUTF(getTagsWrong.c_str());
        }

        // Group by center Y before sorting each row by center X. Using a fixed
        // row anchor avoids a non-transitive, tolerance-based sort comparator.
        const auto centerY = [](const arkscreen::Rect &rect) {
            return static_cast<double>(rect.y) + rect.height / 2.0;
        };
        std::sort(rectList.begin(), rectList.end(), [&](const arkscreen::Rect &a,
                                                       const arkscreen::Rect &b) {
            return centerY(a) < centerY(b);
        });
        for (size_t rowStart = 0; rowStart < rectList.size();) {
            const double rowCenter = centerY(rectList[rowStart]);
            const double rowHeight = rectList[rowStart].height;
            size_t rowEnd = rowStart + 1;
            while (rowEnd < rectList.size() &&
                   centerY(rectList[rowEnd]) - rowCenter <=
                           std::min(rowHeight, static_cast<double>(rectList[rowEnd].height)) / 2.0) {
                ++rowEnd;
            }
            std::stable_sort(rectList.begin() + rowStart, rectList.begin() + rowEnd,
                             [](const arkscreen::Rect &a, const arkscreen::Rect &b) {
                return static_cast<double>(a.x) + a.width / 2.0 <
                       static_cast<double>(b.x) + b.width / 2.0;
            });
            rowStart = rowEnd;
        }

        jboolean *isCopy = nullptr;
        filePath = (*env).GetStringUTFChars(jDataPath, isCopy);
        if (!filePath) {
            AndroidBitmap_unlockPixels(env, jBitmap);
            return nullptr;
        }
        if (!(fp = fopen(filePath, "rb"))) {
            AndroidBitmap_unlockPixels(env, jBitmap);
            pixelsLocked = false;
            (*env).ReleaseStringUTFChars(jDataPath, filePath);
            filePath = nullptr;
            return env->NewStringUTF("WRONG,open OCR asset failed");
        } else {
            // TODO：后续统一 JNI 识别结果格式。
            int cnt = 0;
            char result_tag_all[100] = "";
            strcat(result_tag_all, "RECRUIT,");
            for (auto rect: rectList) {
                arkscreen::Bitmap8 rect_tag;
                arkscreen::Bitmap8 dst_tag;

                fseek(fp, 0, SEEK_SET);

                bitmap.copyRectTo(rect_tag, rect);
                arkscreen::tag::CutTagBorder(rect_tag, dst_tag, jNum);
                rect_tag.release();

                arkscreen::Bitmap8 img_resize;
                const char * result_tag = arkscreen::tag::GetTagText(dst_tag, img_resize, fp);
                strcat(result_tag_all, result_tag);
                strcat(result_tag_all, "_");
                cnt++;
                dst_tag.release();
            }
            bitmap.release();
            fclose(fp);
            fp = nullptr;
            AndroidBitmap_unlockPixels(env, jBitmap);
            pixelsLocked = false;
            std::string result_str = result_tag_all;
            result_str.pop_back();
            (*env).ReleaseStringUTFChars(jDataPath, filePath);
            filePath = nullptr;
            return env->NewStringUTF(result_str.c_str());
        }
    }catch (...){
        if (fp) fclose(fp);
        if (filePath) env->ReleaseStringUTFChars(jDataPath, filePath);
        if (pixelsLocked) {
            AndroidBitmap_unlockPixels(env, jBitmap);
        }
        string errorMsg = "WRONG, error in identification.";
        return env->NewStringUTF(errorMsg.c_str());
    }

}
}
#endif
