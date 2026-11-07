#ifndef MOYUN_TABLES_H
#define MOYUN_TABLES_H
#include "moyun/renderer.h"

namespace moyun {

// 场景帧：每个天气预设被展开为 6 个关键帧，供过渡插值使用。
struct ScenarioFrame {
    Condition condition;
    DayPart dayPart;
    float intensity;
    float progress;
    float skyBlend[3];
    float cloudCoverage;
    float precipitation;
    float fogDensity;
    float flashPower;
};

// 气候常年值：城市 × 月份的平均气温/降水概率。
struct ClimateRecord {
    const char* city;
    int month;          // 1..12
    float meanTemp;
    float highTemp;
    float lowTemp;
    float humidity;
    float precipChance;
    float windSpeed;
    float pressure;
    int sunnyDays;
    int rainDays;
    int snowDays;
};

struct PresetManifestEntry {
    int revision;
    const char* slug;
    const char* label;
    const char* tags[3];
    float energy;       // 视觉强度评分
    int particleBudget;
};

extern const ScenarioFrame kScenarioFrames[];
extern const int kScenarioFrameCount;
extern const ClimateRecord kClimateRecords[];
extern const int kClimateRecordCount;
extern const PresetManifestEntry kPresetManifest[];
extern const int kPresetManifestCount;

const ScenarioFrame* scenarioFrameAt(int revision, int frameIndex);
const ClimateRecord* climateFor(const char* city, int month);
const PresetManifestEntry* manifestFor(int revision);

}  // namespace moyun
#endif
