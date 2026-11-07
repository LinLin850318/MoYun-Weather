#include "moyun/tables.h"
#include <cstring>

namespace moyun {

const ScenarioFrame* scenarioFrameAt(int revision, int frameIndex) {
    if (revision < 1000 || frameIndex < 0 || frameIndex >= 8) return nullptr;
    int index = (revision - 1000) * 8 + frameIndex;
    if (index < 0 || index >= kScenarioFrameCount) return nullptr;
    return &kScenarioFrames[index];
}

const ClimateRecord* climateFor(const char* city, int month) {
    if (!city || month < 1 || month > 12) return nullptr;
    for (int i = 0; i < kClimateRecordCount; ++i) {
        if (std::strcmp(kClimateRecords[i].city, city) == 0 &&
            kClimateRecords[i].month == month) {
            return &kClimateRecords[i];
        }
    }
    return nullptr;
}

const PresetManifestEntry* manifestFor(int revision) {
    for (int i = 0; i < kPresetManifestCount; ++i) {
        if (kPresetManifest[i].revision == revision) return &kPresetManifest[i];
    }
    return nullptr;
}

}  // namespace moyun
