import router from '@ohos.router';
import { Prefs } from '../service/Prefs';

const NAMES: string[] = ['墨韵', '星云', '流光', '晨曦', '暮霭', '朝霞']
const KEYS: string[] = ['classic', 'nebula', 'flow', 'dawn', 'dusk', 'sunrise']

@Entry
@Component
struct Settings {
  @State theme: string = Prefs.theme()
  @State dynamicBg: boolean = Prefs.getBool('dynamic_bg', true)
  @State glass: boolean = Prefs.getBool('glass', true)

  build() {
    Column({ space: 10 }) {
      Row() {
        Text('‹').fontSize(26).fontColor('#FFFFFF').onClick(() => router.back())
        Text('设置').fontSize(18).fontColor('#FFFFFF').margin({ left: 12 })
      }.width('100%').padding({ left: 16, right: 16, top: 12 })

      Column({ space: 4 }) {
        Text('界面主题').fontSize(13).fontColor('#99FFFFFF').width('100%')
        ForEach(NAMES, (n: string, i: number) => {
          Row() {
            Text(n).fontSize(15).fontColor('#FFFFFF').layoutWeight(1)
            if (KEYS[i] === this.theme) Text('✓').fontSize(15).fontColor('#8FE3C8')
          }
          .width('100%').padding({ top: 12, bottom: 12 })
          .onClick(() => { this.theme = KEYS[i]; Prefs.setTheme(KEYS[i]) })
        }, (n: string) => n)
      }
      .padding(16).width('92%').backgroundColor('#1FFFFFFF').borderRadius(18)

      Row() {
        Text('动态天气背景').fontSize(14).fontColor('#FFFFFF').layoutWeight(1)
        Toggle({ type: ToggleType.Switch, isOn: this.dynamicBg })
          .onChange((on: boolean) => { this.dynamicBg = on; Prefs.put('dynamic_bg', on) })
      }
      .padding(16).width('92%').backgroundColor('#1FFFFFFF').borderRadius(18)

      Row() {
        Text('液态玻璃底栏').fontSize(14).fontColor('#FFFFFF').layoutWeight(1)
        Toggle({ type: ToggleType.Switch, isOn: this.glass })
          .onChange((on: boolean) => { this.glass = on; Prefs.put('glass', on) })
      }
      .padding(16).width('92%').backgroundColor('#1FFFFFFF').borderRadius(18)

      Text('所有主题、卡片与动画均为自研渲染，不依赖任何第三方天气引擎。')
        .fontSize(11).fontColor('#80FFFFFF').width('88%').margin({ top: 6 })
    }
    .width('100%').height('100%')
    .backgroundColor('#101820')
  }
}
