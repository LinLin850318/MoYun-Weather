import router from '@ohos.router';

@Entry
@Component
struct About {
  build() {
    Column({ space: 12 }) {
      Text('‹').fontSize(26).fontColor('#FFFFFF').alignSelf(ItemAlign.Start)
        .onClick(() => router.back())
      Text('墨云天气').fontSize(26).fontColor('#FFFFFF')
      Text('Version 2.7.0 · HarmonyOS').fontSize(13).fontColor('#B3FFFFFF')
      Text('全原生自研 · 六主题大气渲染 · 实时天气卡片').fontSize(12).fontColor('#99FFFFFF')
        .margin({ top: 6 })
      Text('本应用所有天气背景、粒子、云层、霞光均由自研 Canvas 引擎绘制，\n不包含任何厂商私有场景包或第三方渲染引擎。')
        .fontSize(12).fontColor('#80FFFFFF').lineHeight(20).margin({ top: 20 })
    }
    .width('100%').height('100%').alignItems(HorizontalAlign.Center)
    .padding({ top: 60 })
    .backgroundColor('#101820')
  }
}
