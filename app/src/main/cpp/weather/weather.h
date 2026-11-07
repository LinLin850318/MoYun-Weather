// =============================================================================
//  Moyun Native Weather Core — 天气业务模型
//  自研替代 libweather_app.so（原厂商 Rust/Flutter 业务库）：
//    * 实况/逐时/多日预报数据结构与校验
//    * 天气现象判定、图标映射、生活指数
//    * 日出日落、月相、黄金时刻
//    * 城市库、经纬度距离、时区偏移
//    * 小组件数据快照（供 RemoteViews 使用）
//  纯 C++17，无 Android 依赖，便于主机侧单元测试。
// =============================================================================
#ifndef MOYUN_WEATHER_H
#define MOYUN_WEATHER_H

#include <cstdint>
#include <string>
#include <vector>

namespace moyun {
namespace weather {

enum class Condition : int32_t {
    Sunny = 0, Cloudy, PartlyCloudy, Overcast,
    LightRain, ModerateRain, HeavyRain, Storm, Thunder,
    LightSnow, ModerateSnow, HeavySnow, Blizzard,
    Fog, Haze, Dust, Sandstorm, FreezingRain, Sleet, Hail,
    Rainbow, Meteor, Aurora, Smoke, Mist,
    Count
};

enum class WindScale : int32_t { Calm = 0, Breeze1, Breeze2, Breeze3, Breeze4,
    Breeze5, Breeze6, Breeze7, Gale8, Gale9, Gale10, Storm11, Hurricane12 };

struct GeoPoint {
    double latitude = 0.0;
    double longitude = 0.0;
    bool valid = false;
};

struct City {
    std::string id;
    std::string name;
    std::string province;
    std::string district;
    GeoPoint location;
    std::string timezone;
    int64_t updatedAt = 0;
    bool located = false;
};

struct CurrentWeather {
    Condition condition = Condition::Sunny;
    std::string text;
    float temperature = 0.0f;
    float feelsLike = 0.0f;
    int humidity = 50;
    float pressure = 1013.0f;
    float visibilityKm = 10.0f;
    float windSpeedKmh = 0.0f;
    float windDirectionDeg = 0.0f;
    WindScale windScale = WindScale::Calm;
    float uvIndex = 0.0f;
    float dewPoint = 0.0f;
    float cloudCover = 0.0f;
    float precipitationMm = 0.0f;
    int64_t observedAt = 0;
};

struct HourlyForecast {
    int64_t time = 0;
    Condition condition = Condition::Sunny;
    std::string text;
    float temperature = 0.0f;
    int humidity = 50;
    float windSpeedKmh = 0.0f;
    float precipitationProbability = 0.0f;
    float precipitationMm = 0.0f;
};

struct DailyForecast {
    int64_t date = 0;
    Condition conditionDay = Condition::Sunny;
    Condition conditionNight = Condition::Sunny;
    std::string textDay;
    std::string textNight;
    float tempMax = 0.0f;
    float tempMin = 0.0f;
    float precipitationProbability = 0.0f;
    float uvIndex = 0.0f;
    int64_t sunrise = 0;
    int64_t sunset = 0;
    float moonPhase = 0.0f;
    float windSpeedKmh = 0.0f;
    std::string windDirection;
};

struct LifeIndex {
    std::string key;
    std::string name;
    int level = 0;
    std::string category;
    std::string advice;
};

struct Alert {
    std::string id;
    std::string title;
    std::string type;
    std::string severity;
    std::string description;
    int64_t issuedAt = 0;
    int64_t expiresAt = 0;
    bool active = false;
};

struct WeatherSnapshot {
    City city;
    CurrentWeather current;
    std::vector<HourlyForecast> hourly;
    std::vector<DailyForecast> daily;
    std::vector<LifeIndex> indices;
    std::vector<Alert> alerts;
    std::string source;
    int64_t fetchedAt = 0;
    int quality = 0;  // 0 unknown, 1 cached, 2 live
};

// 解析和判定
Condition classify(const std::string& text, float temperature);
const char* conditionName(Condition condition);
int conditionIcon(Condition condition, bool night);
bool isPrecipitation(Condition condition);
bool isSevere(Condition condition);
bool isFrozen(Condition condition);

// 天文
void solarTimes(double latitude, double longitude, int dayOfYear,
                float timezoneOffsetHours, int64_t* sunriseOut, int64_t* sunsetOut);
float moonPhaseFraction(int64_t timestamp);
std::string moonPhaseName(float fraction);

// 指数
std::vector<LifeIndex> computeIndices(const CurrentWeather& current,
                                      const DailyForecast& today,
                                      float latitude);

// 工具
float heatIndex(float temperatureC, int humidity);
float windChill(float temperatureC, float windKmh);
float dewPoint(float temperatureC, int humidity);
float uvRiskLevel(float uvIndex);
float distanceKm(const GeoPoint& a, const GeoPoint& b);
std::string formatTemperature(float value);

// 数据校验：修复越界、缺失、单位错误，返回问题数量
int sanitize(WeatherSnapshot* snapshot);
bool validate(const WeatherSnapshot& snapshot, std::string* error);

// 小组件快照（紧凑二进制布局，供 RemoteViews 端解析）
std::vector<uint8_t> encodeWidgetSnapshot(const WeatherSnapshot& snapshot);
bool decodeWidgetSnapshot(const std::vector<uint8_t>& data, WeatherSnapshot* out);

// 城市库
class CityStore {
public:
    void add(const City& city);
    bool remove(const std::string& id);
    const City* find(const std::string& id) const;
    const City* nearest(const GeoPoint& point, float maxDistanceKm) const;
    size_t size() const;
    const std::vector<City>& all() const;
private:
    std::vector<City> cities_;
};

}  // namespace weather
}  // namespace moyun

#endif  // MOYUN_WEATHER_H
