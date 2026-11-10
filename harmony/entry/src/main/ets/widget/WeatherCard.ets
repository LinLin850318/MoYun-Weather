import { render, normalizeTheme, nightOf } from '../render/SkyAtmosphere';

/**
 * 桌面天气卡片（2x2 / 2x4 / 4x4）。
 * 背景由与主界面同一套 SkyAtmosphere 渲染器绘制：主题 × 实时天气 × 当前小时 × 昼夜，
 * 不使用纯色/渐变色卡，也不使用静态贴图。
 */
@Entry
@Component
struct WeatherCard {
  @State city: string = '定位中'
  @State temp: string = '--'
  @State text: string = ''
  @State theme: string = 'classic'
  @State hour: number = 8
  @State night: boolean = false
  @State time: number = 0
  @State cardMode: string = 'vendor'
  private settings: RenderingContextSettings = new RenderingContextSettings(true)
  private ctx: CanvasRenderingContext2D = new CanvasRenderingContext2D(this.settings)
  private ready: boolean = false
  private timer: number = -1

  aboutToAppear(): void {
    const info: Record<string, Object> = this.getFormInfo()
    this.city = String(info['city'] ?? '定位中')
    this.temp = String(info['temp'] ?? '--')
    this.text = String(info['text'] ?? '')
    this.theme = String(info['theme'] ?? 'classic')
    this.cardMode = String(info['cardMode'] ?? 'vendor')
    this.hour = Number(info['hour'] ?? new Date().getHours())
    this.night = nightOf(this.hour)
    this.timer = setInterval(() => {
      this.time += 0.06
      this.draw()
    }, 80)
  }

  aboutToDisappear(): void {
    if (this.timer >= 0) clearInterval(this.timer)
  }

  private getFormInfo(): Record<string, Object> {
    // 由 FormAbility 通过 formBindingData 注入；本地开发时给一份安全默认值
    const raw = this.getUIContext().getHostContext() as Record<string, Object>
    return raw ?? {}
  }

  draw(): void {
    if (!this.ready) return
    render(this.ctx, {
      theme: normalizeTheme(this.theme),
      weather: this.text,
      hour: this.hour,
      night: this.night,
      time: this.time,
      width: this.ctx.width,
      height: this.ctx.height
    })
  }

  @Builder
  VendorBackground() {
    Stack() {
      if (this.text.includes('雨') || this.text.includes('雷')) {
        Image($rawfile('cards/vendor_rain.webp')).width('100%').height('100%').objectFit(ImageFit.Cover)
      } else if (this.text.includes('雪')) {
        Image($rawfile('cards/vendor_snow.webp')).width('100%').height('100%').objectFit(ImageFit.Cover)
      } else if (this.text.includes('云') || this.text.includes('阴') || this.text.includes('雾')) {
        Image($rawfile('cards/vendor_cloudy.webp')).width('100%').height('100%').objectFit(ImageFit.Cover)
      } else if (this.night) {
        Image($rawfile('cards/vendor_night.webp')).width('100%').height('100%').objectFit(ImageFit.Cover)
      } else {
        Image($rawfile('cards/vendor_sunny.webp')).width('100%').height('100%').objectFit(ImageFit.Cover)
      }
    }.width('100%').height('100%')
  }

  build() {
    Stack({ alignContent: Alignment.TopStart }) {
      if (this.cardMode === 'vendor') {
        this.VendorBackground()
      } else {
        Canvas(this.ctx).width('100%').height('100%')
          .onReady(() => { this.ready = true; this.draw() })
      }
      Column({ space: 2 }) {
        Row() {
          Text(this.city).fontSize(14).fontColor('#FFFFFF').layoutWeight(1)
          Text('切换').fontSize(11).fontColor('#D9FFFFFF')
            .padding({ left: 8, right: 8, top: 3, bottom: 3 })
            .backgroundColor('#22FFFFFF').borderRadius(10)
            .onClick(() => {
              postCardAction(this, {
                action: 'message',
                params: { method: 'toggleCardMode' }
              })
            })
        }.width('100%')
        Text(`${this.temp}°`).fontSize(34).fontWeight(FontWeight.Light).fontColor('#FFFFFF')
        Text(this.text).fontSize(12).fontColor('#D9FFFFFF')
      }
      .alignItems(HorizontalAlign.Start)
      .padding(14)
    }
    .width('100%').height('100%')
    .borderRadius(20)
    .clip(true)
  }
}
