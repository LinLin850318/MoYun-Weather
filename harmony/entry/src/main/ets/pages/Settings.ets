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
  @State widgetCardMode: string = Prefs.getString('widget_card_mode', 'vendor')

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

      Column({ space: 8 }) {
        Text('小组件卡片').fontSize(13).fontColor('#99FFFFFF').width('100%')
        Row({ space: 8 }) {
          Button('厂商卡片')
            .fontSize(13).height(34).layoutWeight(1)
            .backgroundColor(this.widgetCardMode === 'vendor' ? '#33FFFFFF' : '#14FFFFFF')
            .fontColor('#FFFFFF')
            .onClick(() => {
              this.widgetCardMode = 'vendor'
              Prefs.put('widget_card_mode', 'vendor')
            })
          Button('实时天气背景')
            .fontSize(13).height(34).layoutWeight(1)
            .backgroundColor(this.widgetCardMode === 'vendor' ? '#33FFFFFF' : '#14FFFFFF')
            .fontColor('#FFFFFF')
            .onClick(() => {
              this.widgetCardMode = 'vendor'
              Prefs.put('widget_card_mode', 'vendor')
            })
        }.width('100%')
        Text('和风令牌已内置，无需填写；界面仅以 ******** 显示，失败时自动回退免 Key 数据源。')
          .fontSize(11).fontColor('#99FFFFFF').width('100%')
      }
      .padding(16).width('92%').backgroundColor('#1FFFFFFF').borderRadius(18)

      Text('主题、卡片与动画全部使用随包素材与本机渲染，不收集任何账号凭据。')
        .fontSize(11).fontColor('#80FFFFFF').width('88%').margin({ top: 6 })
    }
    .width('100%').height('100%')
    .backgroundColor('#101820')
  }
}
