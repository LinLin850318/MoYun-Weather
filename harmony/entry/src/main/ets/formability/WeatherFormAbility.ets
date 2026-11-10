import FormExtensionAbility from '@ohos.app.form.FormExtensionAbility';
import formBindingData from '@ohos.app.form.formBindingData';
import formProvider from '@ohos.app.form.formProvider';
import { WeatherService } from '../service/WeatherService';
import { Prefs } from '../service/Prefs';

/**
 * 卡片刷新：每次系统定时或桌面触发刷新时，拉一次当前城市的实时天气，
 * 把主题、天气文字、温度、小时注入卡片。卡片背景由同一渲染器按这些实时值出图。
 */
export default class WeatherFormAbility extends FormExtensionAbility {
  async onAddForm(want: Want): Promise<formBindingData.FormBindingData> {
    return this.buildData()
  }

  onFormEvent(formId: string, message: string): void {
    // 卡片右上角「切换」：在厂商卡面与实时天色之间切换，立即重绘当前卡片
    try {
      if (message.includes('toggleCardMode')) {
        const next = Prefs.getString('widget_card_mode', 'vendor') === 'vendor' ? 'sky' : 'vendor'
        Prefs.put('widget_card_mode', next)
        this.onUpdateForm(formId)
      }
    } catch (_) {}
  }

  async onUpdateForm(formId: string): Promise<void> {
    const data = await this.buildData()
    await formProvider.updateForm(formId, data)
  }

  private async buildData(): Promise<formBindingData.FormBindingData> {
    let city = '定位中'
    let temp = '--'
    let text = ''
    try {
      const bundle = await WeatherService.load('101010100', Prefs.currentCity())
      city = bundle.now.city
      temp = bundle.now.temp
      text = bundle.now.text
    } catch (_) {
      // 网络不可用时保留卡片上次数据，不闪成空卡
    }
    const hour = new Date().getHours()
    const data: Record<string, Object> = {
      city: city,
      temp: temp,
      text: text,
      theme: Prefs.theme(),
      cardMode: Prefs.getString('widget_card_mode', 'vendor'),
      hour: hour,
      updated: new Date().toISOString()
    }
    return formBindingData.createFormBindingData(data)
  }
}
