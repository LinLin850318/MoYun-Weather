#include "moyun/elements.h"
namespace moyun {
const ElementParam* findElement(Condition condition, Element element, int quality) {
    for (int i = 0; i < kElementCount; ++i) {
        const ElementParam& p = kElementParams[i];
        if (p.condition == condition && p.element == element && p.quality == quality) {
            return &p;
        }
    }
    return nullptr;
}
}
