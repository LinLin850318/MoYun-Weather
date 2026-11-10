import preferences from '@ohos.data.preferences';
import common from '@ohos.app.ability.common';

/**
 * 本地偏好（与 Android 版 PrefsManager 对齐）：
 * 主题、动态背景开关、城市列表、最后定位、每日推送、玻璃底栏、卡片顺序。
 */
export class Prefs {
  private static store: preferences.Preferences | null = null

  static async init(ctx: common.Context): Promise<void> {
    if (Prefs.store == null) {
      Prefs.store = await preferences.getPreferences(ctx, 'moyun_weather')
    }
  }

  static getString(key: string, def: string): string {
    if (Prefs.store == null) return def
    const v = Prefs.store.getSync(key, def)
    return typeof v === 'string' ? v : def
  }

  static getBool(key: string, def: boolean): boolean {
    if (Prefs.store == null) return def
    const v = Prefs.store.getSync(key, def)
    return typeof v === 'boolean' ? v : def
  }

  static getInt(key: string, def: number): number {
    if (Prefs.store == null) return def
    const v = Prefs.store.getSync(key, def)
    return typeof v === 'number' ? v : def
  }

  static async put(key: string, value: string | number | boolean): Promise<void> {
    if (Prefs.store == null) return
    await Prefs.store.put(key, value)
    await Prefs.store.flush()
  }

  static theme(): string {
    return Prefs.getString('theme', 'classic')
  }

  static setTheme(t: string): void {
    Prefs.put('theme', t)
  }

  static cities(): string[] {
    const raw = Prefs.getString('cities', '')
    return raw.length === 0 ? [] : raw.split('|')
  }

  static setCities(list: string[]): void {
    Prefs.put('cities', list.join('|'))
  }

  static currentCity(): string {
    return Prefs.getString('current_city', '定位中')
  }

  static setCurrentCity(city: string): void {
    Prefs.put('current_city', city)
  }
}
