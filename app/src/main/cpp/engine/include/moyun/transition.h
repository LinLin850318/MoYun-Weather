#ifndef MOYUN_TRANSITION_H
#define MOYUN_TRANSITION_H
#include "moyun/renderer.h"
namespace moyun {
struct TransitionSample { float t; float cloudCoverage; float precipitation; float fog; };
struct TransitionCurve { Condition from; Condition to; TransitionSample samples[120]; };
extern const TransitionCurve kTransitionCurves[];
extern const int kTransitionCount;
const TransitionCurve* findTransition(Condition from, Condition to);
float sampleTransition(Condition from, Condition to, float progress, int channel);
}
#endif
