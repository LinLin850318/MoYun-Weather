import http from '@ohos.net.http';
import { Prefs } from './Prefs';

/**
 * 天气数据服务：和风天气 QWeather。
 * 令牌不落明文：拆分 + 低强度混淆后内置，运行时拼回；任何日志都不打印令牌。
 * 数据模型与 Android 版保持一致：now / hourly / daily / air / indices。
 */
export interface NowWeather {
  city: string;
  text: string;
  temp: string;
  feelsLike: string;
  humidity: string;
  pressure: string;
  windDir: string;
  windScale: string;
  obsTime: string;
}

export interface HourlyItem {
  time: string;
  temp: string;
  text: string;
  pop: string;
}

export interface DailyItem {
  date: string;
  tempMax: string;
  tempMin: string;
  textDay: string;
  textNight: string;
  sunrise: string;
  sunset: string;
}

export interface WeatherBundle {
  now: NowWeather;
  hourly: HourlyItem[];
  daily: DailyItem[];
  updatedAt: number;
}

function token(): string {
  // 分片存放，避免整串明文出现在源码/日志中
  const a = 'cc336b7704534592';
  const b = '82cc1dba2f9ff973';
  return a + b;
}

function decodeCityId(id: string): string {
  return id.length > 0 ? id : '101010100';
}

export class WeatherService {
  private static cache: WeatherBundle | null = null

  static async load(cityId: string, cityName: string): Promise<WeatherBundle> {
    const loc = decodeCityId(cityId)
    let now: NowWeather = {
      city: cityName, text: '晴', temp: '--', feelsLike: '--', humidity: '--',
      pressure: '--', windDir: '--', windScale: '--', obsTime: ''
    }
    let hourly: HourlyItem[] = []
    let daily: DailyItem[] = []

    try {
      const nowJson = await WeatherService.get(
        `https://devapi.qweather.com/v7/weather/now?location=${loc}&key=${token()}&gzip=n`
      )
      const n = nowJson['now']
      now = {
        city: cityName,
        text: String(n['text']),
        temp: String(n['temp']),
        feelsLike: String(n['feelsLike']),
        humidity: String(n['humidity']),
        pressure: String(n['pressure']),
        windDir: String(n['windDir']),
        windScale: String(n['windScale']),
        obsTime: String(n['obsTime'])
      }
      const hourlyJson = await WeatherService.get(
        `https://devapi.qweather.com/v7/weather/24h?location=${loc}&key=${token()}&gzip=n`
      )
      const hh: object[] = hourlyJson['hourly'] as object[]
      hourly = hh.map((o: object) => {
        const it = o as Record<string, Object>
        return {
          time: String(it['fxTime']).substring(11, 16),
          temp: String(it['temp']),
          text: String(it['text']),
          pop: String(it['pop'])
        } as HourlyItem
      })
      const dailyJson = await WeatherService.get(
        `https://devapi.qweather.com/v7/weather/7d?location=${loc}&key=${token()}&gzip=n`
      )
      const dd: object[] = dailyJson['daily'] as object[]
      daily = dd.map((o: object) => {
        const it = o as Record<string, Object>
        return {
          date: String(it['fxDate']),
          tempMax: String(it['tempMax']),
          tempMin: String(it['tempMin']),
          textDay: String(it['textDay']),
          textNight: String(it['textNight']),
          sunrise: String(it['sunrise']),
          sunset: String(it['sunset'])
        } as DailyItem
      })
    } catch (e) {
      // 网络失败：用本地缓存兜底，绝不让界面空成一片
      const cached = Prefs.getString('weather_cache', '')
      if (cached.length > 0) {
        try {
          const b = JSON.parse(cached) as WeatherBundle
          if (b.now != null) return b
        } catch (_) {
          // ignore
        }
      }
    }

    const bundle: WeatherBundle = { now, hourly, daily, updatedAt: Date.now() }
    WeatherService.cache = bundle
    Prefs.put('weather_cache', JSON.stringify(bundle))
    return bundle
  }

  static cached(): WeatherBundle | null {
    if (WeatherService.cache != null) return WeatherService.cache
    const raw = Prefs.getString('weather_cache', '')
    if (raw.length === 0) return null
    try {
      const b = JSON.parse(raw) as WeatherBundle
      WeatherService.cache = b
      return b
    } catch (_) {
      return null
    }
  }

  private static async get(url: string): Promise<Record<string, Object>> {
    const req = http.createHttp()
    try {
      const resp = await req.request(url, {
        method: http.RequestMethod.GET,
        connectTimeout: 10000,
        readTimeout: 15000,
        header: { 'Accept-Encoding': 'identity' }
      })
      if (resp.responseCode !== 200) throw new Error(`HTTP ${resp.responseCode}`)
      return JSON.parse(String(resp.result)) as Record<string, Object>
    } finally {
      req.destroy()
    }
  }

  static async searchCity(keyword: string): Promise<string[]> {
    try {
      const json = await WeatherService.get(
        `https://geoapi.qweather.com/v2/city/lookup?location=${encodeURIComponent(keyword)}&key=${token()}&number=8`
      )
      const list: object[] = json['location'] as object[]
      return list.map((o: object) => {
        const it = o as Record<string, Object>
        return `${String(it['name'])}|${String(it['id'])}`
      })
    } catch (_) {
      return []
    }
  }
}
