#include "moyun/transition.h"
#include <algorithm>
namespace moyun {
const TransitionCurve* findTransition(Condition from, Condition to) {
    for (int i = 0; i < kTransitionCount; ++i) {
        if (kTransitionCurves[i].from == from && kTransitionCurves[i].to == to) {
            return &kTransitionCurves[i];
        }
    }
    return nullptr;
}
float sampleTransition(Condition from, Condition to, float progress, int channel) {
    const TransitionCurve* curve = findTransition(from, to);
    if (!curve) return 0.0f;
    float t = std::max(0.0f, std::min(1.0f, progress));
    int index = static_cast<int>(t * 119.0f);
    const TransitionSample& sample = curve->samples[index];
    switch (channel) {
        case 0: return sample.cloudCoverage;
        case 1: return sample.precipitation;
        case 2: return sample.fog;
        default: return sample.t;
    }
}
}
