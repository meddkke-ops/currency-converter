#include <jni.h>
#include <string>
#include <vector>
#include <sstream>
#include <iomanip>
#include <cmath>
#include <cstdlib>
#include <algorithm>
#include <cctype>
#include <stdexcept>
#include <android/log.h>

#define LOG_TAG "CurrencyNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

static std::string trim(const std::string& s) {
    size_t start = 0;
    while (start < s.size() && std::isspace(static_cast<unsigned char>(s[start]))) start++;
    size_t end = s.size();
    while (end > start && std::isspace(static_cast<unsigned char>(s[end - 1]))) end--;
    return s.substr(start, end - start);
}

static std::string removeTags(const std::string& s) {
    std::string out;
    bool inTag = false;
    for (char c : s) {
        if (c == '<') inTag = true;
        else if (c == '>') inTag = false;
        else if (!inTag) out += c;
    }
    return out;
}

static std::string extractNumber(const std::string& s) {
    std::string num;
    for (char c : s) {
        if (std::isdigit(static_cast<unsigned char>(c)) || c == '.' || c == '-') {
            num += c;
        }
    }
    return num;
}

static std::vector<double> extractRates(const std::string& html) {
    std::vector<double> rates;
    const std::string marker = "transition-colors";
    size_t pos = 0;

    while ((pos = html.find(marker, pos)) != std::string::npos) {
        size_t open = html.rfind('<', pos);
        if (open == std::string::npos) break;

        size_t gt = html.find('>', pos);
        if (gt == std::string::npos) break;

        size_t close = html.find("</span>", gt);
        if (close == std::string::npos) break;

        std::string inner = html.substr(gt + 1, close - gt - 1);
        std::string clean = trim(removeTags(inner));
        std::string num = extractNumber(clean);

        if (!num.empty()) {
            try {
                double v = std::stod(num);
                rates.push_back(v);
            } catch (...) {
                LOGE("Failed to parse number: %s", num.c_str());
            }
        }
        pos = close + 7;
    }
    return rates;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_meddkke_currencyconverter_MainActivity_parseRates(JNIEnv* env, jobject, jstring html) {
    if (html == nullptr) return env->NewStringUTF("0,0");

    const char* chars = env->GetStringUTFChars(html, nullptr);
    if (chars == nullptr) return env->NewStringUTF("0,0");

    std::string htmlStr(chars);
    env->ReleaseStringUTFChars(html, chars);

    std::vector<double> rates = extractRates(htmlStr);

    double sell = 0.0;
    double buy = 0.0;

    if (rates.size() >= 2) {
        sell = rates[0];
        buy = rates[1];
    } else if (rates.size() == 1) {
        sell = rates[0];
        buy = rates[0];
    } else {
        LOGE("No rates found in HTML");
        return env->NewStringUTF("0,0");
    }

    std::ostringstream oss;
    oss << std::fixed << std::setprecision(2) << sell << "," << buy;
    return env->NewStringUTF(oss.str().c_str());
}

extern "C" JNIEXPORT jdouble JNICALL
Java_com_meddkke_currencyconverter_MainActivity_convert(JNIEnv*, jobject, jdouble amount, jdouble rate, jboolean toSyp) {
    if (rate <= 0.0) return 0.0;
    if (toSyp) {
        return amount * (rate * 100.0);
    } else {
        return amount / (rate * 100.0);
    }
}
