#ifndef MOYUN_ELEMENTS_H
#define MOYUN_ELEMENTS_H
#include "moyun/renderer.h"
namespace moyun {
enum class Element : int { CloudLow = 0, CloudHigh, Rain, Snow, Fog, Glow, Star, Ground, Count };
struct ElementParam {
    Condition condition;
    Element element;
    int quality;
    float density;
    float opacity;
    float size;
    unsigned drawOrder;
};
extern const ElementParam kElementParams[];
extern const int kElementCount;
const ElementParam* findElement(Condition condition, Element element, int quality);
}
#endif
