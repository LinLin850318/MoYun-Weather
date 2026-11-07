// =============================================================================
//  Moyun Native Weather Core — 实现
//  纯 C++17，无 Android 依赖；所有函数可在主机侧单元测试。
// =============================================================================
#include "weather.h"

#include <algorithm>
#include <cmath>
#include <cstring>
#include <ctime>

namespace moyun {
namespace weather {

namespace {
constexpr double kEarthRadiusKm = 6371.0088;
constexpr float kKelvin = 273.15f;

int64_t dayStartUtc(int64_t timestamp) {
    return timestamp - (timestamp % 86400);
}

float toRad(double degrees) { return static_cast<float>(degrees * 3.14159265358979 / 180.0); }
float toDeg(float radians) { return static_cast<float>(radians * 180.0 / 3.14159265358979); }

}  // namespace

Condition classify(const std::string& text, float temperature) {
    struct Rule {
        const char* token;
        Condition condition;
    };
    static const Rule kRules[] = {
        {"雷", Condition::Thunder}, {"冰雹", Condition::Hail}, {"雹", Condition::Hail},
        {"冻雨", Condition::FreezingRain}, {"雨夹雪", Condition::Sleet},
        {"暴雨", Condition::Storm}, {"大雨", Condition::HeavyRain},
        {"中雨", Condition::ModerateRain}, {"小雨", Condition::LightRain},
        {"雨", Condition::LightRain},
        {"暴雪", Condition::Blizzard}, {"大雪", Condition::HeavySnow},
        {"中雪", Condition::ModerateSnow}, {"小雪", Condition::LightSnow},
        {"雪", Condition::LightSnow},
        {"强沙尘", Condition::Sandstorm}, {"沙尘暴", Condition::Sandstorm},
        {"扬沙", Condition::Sandstorm}, {"沙", Condition::Dust}, {"尘", Condition::Dust},
        {"重度霾", Condition::Smoke}, {"霾", Condition::Haze},
        {"浓雾", Condition::Fog}, {"雾", Condition::Fog}, {"轻雾", Condition::Mist},
        {"阴", Condition::Overcast}, {"多云", Condition::PartlyCloudy},
        {"少云", Condition::PartlyCloudy}, {"晴", Condition::Sunny},
    };
    for (const auto& rule : kRules) {
        if (text.find(rule.token) != std::string::npos) {
            if (rule.condition == Condition::LightRain && temperature < 0.5f) {
                return Condition::Sleet;
            }
            return rule.condition;
        }
    }
    return Condition::Cloudy;
}

const char* conditionName(Condition condition) {
    static const char* kNames[] = {
        "晴", "多云", "少云", "阴", "小雨", "中雨", "大雨", "暴雨", "雷阵雨",
        "小雪", "中雪", "大雪", "暴雪", "雾", "霾", "浮尘", "沙尘暴", "冻雨",
        "雨夹雪", "冰雹", "彩虹", "流星", "极光", "烟", "轻雾"
    };
    int index = static_cast<int>(condition);
    if (index < 0 || index >= static_cast<int>(Condition::Count)) return "未知";
    return kNames[index];
}

int conditionIcon(Condition condition, bool night) {
    // 图标编号与资源数组顺序一致，夜晚的晴/少云使用月亮图标。
    switch (condition) {
        case Condition::Sunny: return night ? 31 : 0;
        case Condition::PartlyCloudy: return night ? 32 : 1;
        case Condition::Cloudy: return 2;
        case Condition::Overcast: return 3;
        case Condition::LightRain: return 4;
        case Condition::ModerateRain: return 5;
        case Condition::HeavyRain: return 6;
        case Condition::Storm: return 7;
        case Condition::Thunder: return 8;
        case Condition::LightSnow: return 9;
        case Condition::ModerateSnow: return 10;
        case Condition::HeavySnow: return 11;
        case Condition::Blizzard: return 12;
        case Condition::Fog: return 13;
        case Condition::Haze: return 14;
        case Condition::Dust: return 15;
        case Condition::Sandstorm: return 16;
        case Condition::FreezingRain: return 17;
        case Condition::Sleet: return 18;
        case Condition::Hail: return 19;
        case Condition::Rainbow: return 20;
        case Condition::Meteor: return 21;
        case Condition::Aurora: return 22;
        case Condition::Smoke: return 23;
        case Condition::Mist: return 24;
        default: return 2;
    }
}

bool isPrecipitation(Condition condition) {
    return condition >= Condition::LightRain && condition <= Condition::Hail &&
           condition != Condition::Fog && condition != Condition::Haze;
}

bool isSevere(Condition condition) {
    switch (condition) {
        case Condition::Storm:
        case Condition::Thunder:
        case Condition::Blizzard:
        case Condition::Sandstorm:
        case Condition::Hail:
        case Condition::HeavyRain:
        case Condition::HeavySnow:
            return true;
        default:
            return false;
    }
}

bool isFrozen(Condition condition) {
    switch (condition) {
        case Condition::LightSnow:
        case Condition::ModerateSnow:
        case Condition::HeavySnow:
        case Condition::Blizzard:
        case Condition::FreezingRain:
        case Condition::Sleet:
        case Condition::Hail:
            return true;
        default:
            return false;
    }
}

void solarTimes(double latitude, double longitude, int dayOfYear,
                float timezoneOffsetHours, int64_t* sunriseOut, int64_t* sunsetOut) {
    if (!sunriseOut || !sunsetOut) return;
    double latRad = latitude * 3.14159265358979 / 180.0;
    double declination = 23.44 * std::sin(2.0 * 3.14159265358979 *
        (dayOfYear - 81) / 365.0) * 3.14159265358979 / 180.0;
    double cosHour = -std::tan(latRad) * std::tan(declination);
    cosHour = std::max(-1.0, std::min(1.0, cosHour));
    double hourAngle = std::acos(cosHour) * 180.0 / 3.14159265358979;
    double solarNoon = 12.0 - longitude / 15.0 + timezoneOffsetHours;
    double sunriseHour = solarNoon - hourAngle / 15.0;
    double sunsetHour = solarNoon + hourAngle / 15.0;
    int64_t base = dayStartUtc(static_cast<int64_t>(std::time(nullptr)) +
                               static_cast<int64_t>(dayOfYear - 1) * 86400);
    *sunriseOut = base + static_cast<int64_t>(sunriseHour * 3600.0);
    *sunsetOut = base + static_cast<int64_t>(sunsetHour * 3600.0);
}

float moonPhaseFraction(int64_t timestamp) {
    constexpr double kSynodic = 29.530588853;
    // 2000-01-06 18:14 UTC 为已知新月基准
    constexpr int64_t kNewMoonBase = 947182440;
    double days = (timestamp - kNewMoonBase) / 86400.0;
    double phase = std::fmod(days / kSynodic, 1.0);
    if (phase < 0) phase += 1.0;
    return static_cast<float>(phase);
}

std::string moonPhaseName(float fraction) {
    if (fraction < 0.03f || fraction > 0.97f) return "新月";
    if (fraction < 0.22f) return "蛾眉月";
    if (fraction < 0.28f) return "上弦月";
    if (fraction < 0.47f) return "盈凸月";
    if (fraction < 0.53f) return "满月";
    if (fraction < 0.72f) return "亏凸月";
    if (fraction < 0.78f) return "下弦月";
    return "残月";
}

float heatIndex(float temperatureC, int humidity) {
    if (temperatureC < 27.0f) return temperatureC;
    float t = temperatureC;
    float rh = static_cast<float>(humidity);
    float hi = -8.784695f + 1.61139411f * t + 2.338549f * rh -
               0.14611605f * t * rh - 0.012308094f * t * t -
               0.016424828f * rh * rh + 0.002211732f * t * t * rh +
               0.00072546f * t * rh * rh - 0.000003582f * t * t * rh * rh;
    return std::max(t, hi);
}

float windChill(float temperatureC, float windKmh) {
    if (temperatureC > 10.0f || windKmh < 4.8f) return temperatureC;
    float v = std::pow(windKmh, 0.16f);
    return 13.12f + 0.6215f * temperatureC - 11.37f * v + 0.3965f * temperatureC * v;
}

float dewPoint(float temperatureC, int humidity) {
    float rh = std::max(1, std::min(100, humidity)) / 100.0f;
    float a = 17.27f;
    float b = 237.7f;
    float alpha = (a * temperatureC) / (b + temperatureC) + std::log(rh);
    return (b * alpha) / (a - alpha);
}

float uvRiskLevel(float uvIndex) {
    if (uvIndex < 3.0f) return 1.0f;
    if (uvIndex < 6.0f) return 2.0f;
    if (uvIndex < 8.0f) return 3.0f;
    if (uvIndex < 11.0f) return 4.0f;
    return 5.0f;
}

float distanceKm(const GeoPoint& a, const GeoPoint& b) {
    if (!a.valid || !b.valid) return -1.0f;
    float lat1 = toRad(a.latitude);
    float lat2 = toRad(b.latitude);
    float dLat = toRad(b.latitude - a.latitude);
    float dLon = toRad(b.longitude - a.longitude);
    float h = std::sin(dLat / 2) * std::sin(dLat / 2) +
              std::cos(lat1) * std::cos(lat2) * std::sin(dLon / 2) * std::sin(dLon / 2);
    return static_cast<float>(2.0 * kEarthRadiusKm * std::asin(std::sqrt(h)));
}

std::string formatTemperature(float value) {
    char buffer[16];
    std::snprintf(buffer, sizeof(buffer), "%.0f°", value);
    return std::string(buffer);
}

std::vector<LifeIndex> computeIndices(const CurrentWeather& current,
                                      const DailyForecast& today,
                                      float latitude) {
    std::vector<LifeIndex> out;
    out.reserve(8);

    {
        LifeIndex index;
        index.key = "sport";
        index.name = "运动指数";
        if (isPrecipitation(current.condition) || isSevere(current.condition)) {
            index.level = 1;
            index.category = "不宜";
            index.advice = "有降水，建议改为室内运动";
        } else if (current.temperature > 32.0f) {
            index.level = 2;
            index.category = "较不宜";
            index.advice = "气温较高，注意补水与防晒";
        } else {
            index.level = 3;
            index.category = "较适宜";
            index.advice = "天气较好，适合户外运动";
        }
        out.push_back(index);
    }

    {
        LifeIndex index;
        index.key = "car_wash";
        index.name = "洗车指数";
        bool rainSoon = today.precipitationProbability > 40.0f ||
                        isPrecipitation(current.condition);
        index.level = rainSoon ? 1 : 3;
        index.category = rainSoon ? "不宜" : "适宜";
        index.advice = rainSoon ? "未来有降水，洗车后易被雨水和泥水污染"
                                : "天气晴好，适合洗车";
        out.push_back(index);
    }

    {
        LifeIndex index;
        index.key = "uv";
        index.name = "紫外线指数";
        float risk = uvRiskLevel(today.uvIndex);
        index.level = static_cast<int>(risk);
        index.category = risk >= 4 ? "很强" : (risk >= 3 ? "强" : (risk >= 2 ? "中等" : "弱"));
        index.advice = risk >= 3 ? "外出请涂抹防晒霜并佩戴帽子" : "紫外线较弱，可正常外出";
        out.push_back(index);
    }

    {
        LifeIndex index;
        index.key = "dressing";
        index.name = "穿衣指数";
        float feels = windChill(current.temperature, current.windSpeedKmh);
        if (feels < 0.0f) {
            index.level = 1; index.category = "寒冷";
            index.advice = "建议羽绒服、厚毛衣与保暖内衣";
        } else if (feels < 10.0f) {
            index.level = 2; index.category = "较冷";
            index.advice = "建议大衣、夹克加毛衣";
        } else if (feels < 20.0f) {
            index.level = 3; index.category = "舒适";
            index.advice = "建议长袖衬衫或薄外套";
        } else if (feels < 28.0f) {
            index.level = 4; index.category = "较热";
            index.advice = "建议短袖、薄裙等夏季服装";
        } else {
            index.level = 5; index.category = "炎热";
            index.advice = "建议轻薄透气衣物，注意防暑";
        }
        out.push_back(index);
    }

    {
        LifeIndex index;
        index.key = "cold";
        index.name = "感冒指数";
        float delta = std::fabs(today.tempMax - today.tempMin);
        index.level = delta > 12.0f ? 3 : (delta > 8.0f ? 2 : 1);
        index.category = index.level == 3 ? "易发" : (index.level == 2 ? "较易发" : "少发");
        index.advice = index.level >= 2 ? "昼夜温差大，注意及时增减衣物"
                                        : "温差较小，感冒风险低";
        out.push_back(index);
    }

    {
        LifeIndex index;
        index.key = "air";
        index.name = "空气污染扩散";
        bool poor = current.visibilityKm < 5.0f || isSevere(current.condition);
        index.level = poor ? 1 : 3;
        index.category = poor ? "较差" : "良好";
        index.advice = poor ? "建议减少户外活动并关闭门窗" : "扩散条件良好，适宜开窗通风";
        out.push_back(index);
    }

    {
        LifeIndex index;
        index.key = "fishing";
        index.name = "钓鱼指数";
        bool good = !isPrecipitation(current.condition) &&
                    current.windSpeedKmh < 20.0f && !isSevere(current.condition);
        index.level = good ? 3 : 1;
        index.category = good ? "适宜" : "不宜";
        index.advice = good ? "风力适中，适合垂钓" : "天气不佳，不建议外出垂钓";
        out.push_back(index);
    }

    {
        LifeIndex index;
        index.key = "allergy";
        index.name = "过敏指数";
        bool windy = current.windSpeedKmh > 18.0f;
        index.level = windy ? 3 : 1;
        index.category = windy ? "易发" : "不易发";
        index.advice = windy ? "风力较大，花粉易扩散，过敏人群注意防护"
                             : "气象条件不利于过敏原扩散";
        out.push_back(index);
    }
    return out;
}

int sanitize(WeatherSnapshot* snapshot) {
    if (!snapshot) return 0;
    int issues = 0;
    auto& current = snapshot->current;
    if (current.temperature < -90.0f || current.temperature > 60.0f) {
        current.temperature = 20.0f;
        ++issues;
    }
    if (current.humidity < 0 || current.humidity > 100) {
        current.humidity = std::max(0, std::min(100, current.humidity));
        ++issues;
    }
    if (current.pressure < 800.0f || current.pressure > 1100.0f) {
        current.pressure = 1013.0f;
        ++issues;
    }
    if (current.visibilityKm < 0.0f || current.visibilityKm > 100.0f) {
        current.visibilityKm = 10.0f;
        ++issues;
    }
    if (current.windSpeedKmh < 0.0f) {
        current.windSpeedKmh = 0.0f;
        ++issues;
    }
    for (auto& hourly : snapshot->hourly) {
        if (hourly.humidity < 0 || hourly.humidity > 100) {
            hourly.humidity = 60;
            ++issues;
        }
        if (hourly.precipitationProbability < 0.0f ||
            hourly.precipitationProbability > 100.0f) {
            hourly.precipitationProbability =
                std::max(0.0f, std::min(100.0f, hourly.precipitationProbability));
            ++issues;
        }
    }
    for (auto& daily : snapshot->daily) {
        if (daily.tempMax < daily.tempMin) std::swap(daily.tempMax, daily.tempMin);
        if (daily.tempMax > 60.0f || daily.tempMin < -90.0f) {
            daily.tempMax = std::max(-90.0f, std::min(60.0f, daily.tempMax));
            daily.tempMin = std::max(-90.0f, std::min(60.0f, daily.tempMin));
            ++issues;
        }
    }
    if (snapshot->city.name.empty()) {
        snapshot->city.name = "当前位置";
        ++issues;
    }
    return issues;
}

bool validate(const WeatherSnapshot& snapshot, std::string* error) {
    if (snapshot.city.id.empty()) {
        if (error) *error = "city id empty";
        return false;
    }
    if (snapshot.current.temperature < -90.0f || snapshot.current.temperature > 60.0f) {
        if (error) *error = "temperature out of range";
        return false;
    }
    if (snapshot.hourly.size() > 240) {
        if (error) *error = "hourly overflow";
        return false;
    }
    if (snapshot.daily.size() > 40) {
        if (error) *error = "daily overflow";
        return false;
    }
    for (size_t i = 1; i < snapshot.hourly.size(); ++i) {
        if (snapshot.hourly[i].time <= snapshot.hourly[i - 1].time) {
            if (error) *error = "hourly time not monotonic";
            return false;
        }
    }
    for (size_t i = 1; i < snapshot.daily.size(); ++i) {
        if (snapshot.daily[i].date <= snapshot.daily[i - 1].date) {
            if (error) *error = "daily date not monotonic";
            return false;
        }
    }
    return true;
}

std::vector<uint8_t> encodeWidgetSnapshot(const WeatherSnapshot& snapshot) {
    std::vector<uint8_t> out;
    auto putU8 = [&out](uint8_t v) { out.push_back(v); };
    auto putU16 = [&out](uint16_t v) {
        out.push_back(static_cast<uint8_t>(v & 0xFF));
        out.push_back(static_cast<uint8_t>((v >> 8) & 0xFF));
    };
    auto putI32 = [&out](int32_t v) {
        for (int i = 0; i < 4; ++i) out.push_back(static_cast<uint8_t>((v >> (8 * i)) & 0xFF));
    };
    auto putFloat = [&out](float v) {
        union { float f; uint32_t u; } c;
        c.f = v;
        for (int i = 0; i < 4; ++i) out.push_back(static_cast<uint8_t>((c.u >> (8 * i)) & 0xFF));
    };
    auto putString = [&out, &putU16](const std::string& s) {
        putU16(static_cast<uint16_t>(std::min<size_t>(s.size(), 65535)));
        out.insert(out.end(), s.begin(), s.begin() + std::min<size_t>(s.size(), 65535));
    };

    putU8(1);  // 版本号
    putString(snapshot.city.name);
    putString(snapshot.current.text);
    putU8(static_cast<uint8_t>(snapshot.current.condition));
    putFloat(snapshot.current.temperature);
    putFloat(snapshot.current.feelsLike);
    putU16(static_cast<uint16_t>(snapshot.current.humidity));
    putFloat(snapshot.current.pressure);
    putFloat(snapshot.current.visibilityKm);
    putFloat(snapshot.current.windSpeedKmh);
    putU8(static_cast<uint8_t>(snapshot.current.windScale));
    putU16(static_cast<uint16_t>(std::min<size_t>(snapshot.daily.size(), 7)));
    for (size_t i = 0; i < std::min<size_t>(snapshot.daily.size(), 7); ++i) {
        const auto& d = snapshot.daily[i];
        putI32(static_cast<int32_t>(d.date));
        putU8(static_cast<uint8_t>(d.conditionDay));
        putFloat(d.tempMax);
        putFloat(d.tempMin);
        putFloat(d.precipitationProbability);
        putString(d.textDay);
    }
    putU8(static_cast<uint8_t>(std::min<size_t>(snapshot.alerts.size(), 4)));
    for (size_t i = 0; i < std::min<size_t>(snapshot.alerts.size(), 4); ++i) {
        putString(snapshot.alerts[i].title);
        putString(snapshot.alerts[i].severity);
    }
    return out;
}

bool decodeWidgetSnapshot(const std::vector<uint8_t>& data, WeatherSnapshot* out) {
    if (!out || data.size() < 4) return false;
    size_t pos = 0;
    auto readU8 = [&](uint8_t* v) -> bool {
        if (pos >= data.size()) return false;
        *v = data[pos++];
        return true;
    };
    auto readU16 = [&](uint16_t* v) -> bool {
        if (pos + 2 > data.size()) return false;
        *v = static_cast<uint16_t>(data[pos] | (data[pos + 1] << 8));
        pos += 2;
        return true;
    };
    auto readI32 = [&](int32_t* v) -> bool {
        if (pos + 4 > data.size()) return false;
        *v = static_cast<int32_t>(data[pos] | (data[pos + 1] << 8) |
                                  (data[pos + 2] << 16) | (data[pos + 3] << 24));
        pos += 4;
        return true;
    };
    auto readFloat = [&](float* v) -> bool {
        int32_t raw = 0;
        if (!readI32(&raw)) return false;
        union { int32_t i; float f; } c;
        c.i = raw;
        *v = c.f;
        return true;
    };
    auto readString = [&](std::string* s) -> bool {
        uint16_t len = 0;
        if (!readU16(&len)) return false;
        if (pos + len > data.size()) return false;
        s->assign(data.begin() + pos, data.begin() + pos + len);
        pos += len;
        return true;
    };

    *out = WeatherSnapshot();
    uint8_t version = 0;
    if (!readU8(&version) || version != 1) return false;
    if (!readString(&out->city.name)) return false;
    if (!readString(&out->current.text)) return false;
    uint8_t condition = 0;
    if (!readU8(&condition)) return false;
    out->current.condition = static_cast<Condition>(condition);
    if (!readFloat(&out->current.temperature)) return false;
    if (!readFloat(&out->current.feelsLike)) return false;
    uint16_t humidity = 0;
    if (!readU16(&humidity)) return false;
    out->current.humidity = static_cast<int>(humidity);
    if (!readFloat(&out->current.pressure)) return false;
    if (!readFloat(&out->current.visibilityKm)) return false;
    if (!readFloat(&out->current.windSpeedKmh)) return false;
    uint8_t scale = 0;
    if (!readU8(&scale)) return false;
    out->current.windScale = static_cast<WindScale>(scale);
    uint16_t dailyCount = 0;
    if (!readU16(&dailyCount)) return false;
    out->daily.reserve(dailyCount);
    for (uint16_t i = 0; i < dailyCount; ++i) {
        DailyForecast d;
        int32_t date = 0;
        if (!readI32(&date)) return false;
        d.date = date;
        uint8_t cond = 0;
        if (!readU8(&cond)) return false;
        d.conditionDay = static_cast<Condition>(cond);
        if (!readFloat(&d.tempMax) || !readFloat(&d.tempMin) ||
            !readFloat(&d.precipitationProbability)) return false;
        if (!readString(&d.textDay)) return false;
        out->daily.push_back(d);
    }
    uint8_t alertCount = 0;
    if (!readU8(&alertCount)) return false;
    for (uint8_t i = 0; i < alertCount; ++i) {
        Alert alert;
        if (!readString(&alert.title)) return false;
        if (!readString(&alert.severity)) return false;
        alert.active = true;
        out->alerts.push_back(alert);
    }
    return true;
}

void CityStore::add(const City& city) {
    for (auto& existing : cities_) {
        if (existing.id == city.id) {
            existing = city;
            return;
        }
    }
    cities_.push_back(city);
}

bool CityStore::remove(const std::string& id) {
    for (auto it = cities_.begin(); it != cities_.end(); ++it) {
        if (it->id == id) {
            cities_.erase(it);
            return true;
        }
    }
    return false;
}

const City* CityStore::find(const std::string& id) const {
    for (const auto& city : cities_) {
        if (city.id == id) return &city;
    }
    return nullptr;
}

const City* CityStore::nearest(const GeoPoint& point, float maxDistanceKm) const {
    const City* best = nullptr;
    float bestDistance = maxDistanceKm;
    for (const auto& city : cities_) {
        float d = distanceKm(point, city.location);
        if (d >= 0.0f && d < bestDistance) {
            bestDistance = d;
            best = &city;
        }
    }
    return best;
}

size_t CityStore::size() const { return cities_.size(); }
const std::vector<City>& CityStore::all() const { return cities_; }

}  // namespace weather
}  // namespace moyun
