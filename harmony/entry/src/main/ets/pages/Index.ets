import router from '@ohos.router';
import componentSnapshot from '@ohos.arkui.componentSnapshot';
import image from '@ohos.multimedia.image';
import { Prefs } from '../service/Prefs';
import { WeatherService, WeatherBundle, HourlyItem, DailyItem } from '../service/WeatherService';
import { render, normalizeTheme, nightOf } from '../render/SkyAtmosphere';
import { DailyBriefing } from '../service/DailyBriefing';

const THEME_NAMES: string[] = ['墨韵', '星云', '流光', '晨曦', '暮霭', '朝霞'];
const THEME_KEYS: string[] = ['classic', 'nebula', 'flow', 'dawn', 'dusk', 'sunrise'];

@Entry
@Component
struct Index {
  @State bundle: WeatherBundle | null = null
  @State themeKey: string = 'classic'
  @State themeName: string = '墨韵'
  @State hour: number = new Date().getHours()
  @State showThemeSheet: boolean = false
  @State showShare: boolean = false
  @State shareUri: string = ''
  private settings: RenderingContextSettings = new RenderingContextSettings(true)
  private ctx: CanvasRenderingContext2D = new CanvasRenderingContext2D(this.settings)
  private timer: number = -1
  private time: number = 0
  private ready: boolean = false

  aboutToAppear(): void {
    Prefs.init(getContext(this) as common.UIAbilityContext)
    this.themeKey = Prefs.theme()
    const idx = THEME_KEYS.indexOf(this.themeKey)
    this.themeName = THEME_NAMES[idx >= 0 ? idx : 0]
    this.refresh()
    this.timer = setInterval(() => {
      this.time += 0.06
      this.hour = new Date().getHours()
      this.draw()
    }, 60)
  }

  aboutToDisappear(): void {
    if (this.timer >= 0) clearInterval(this.timer)
  }

  async refresh(): Promise<void> {
    const city = Prefs.currentCity()
    const cityId = Prefs.getString('current_city_id', '101010100')
    this.bundle = await WeatherService.load(cityId, city)
  }

  draw(): void {
    if (!this.ready) return
    const w = this.ctx.width
    const h = this.ctx.height
    if (w <= 0 || h <= 0) return
    const text = this.bundle == null ? '' : this.bundle.now.text
    render(this.ctx, {
      theme: normalizeTheme(this.themeKey),
      weather: text,
      hour: this.hour,
      night: nightOf(this.hour),
      time: this.time,
      width: w,
      height: h
    })
  }

  build() {
    Stack({ alignContent: Alignment.TopStart }) {
      Canvas(this.ctx)
        .width('100%')
        .height('100%')
        .onReady(() => {
          this.ready = true
          this.draw()
        })

      Scroll() {
        Column({ space: 14 }) {
          // 顶栏：城市 + 刷新 + 设置
          Row() {
            Column({ space: 2 }) {
              Text(this.bundle == null ? '定位中' : this.bundle.now.city)
                .fontSize(20).fontWeight(FontWeight.Medium).fontColor('#FFFFFF')
              Text(this.bundle == null ? '' : `${this.bundle.now.obsTime.substring(11, 16)} 更新`)
                .fontSize(11).fontColor('#CCFFFFFF')
            }.alignItems(HorizontalAlign.Start).layoutWeight(1)
            Text(this.themeName)
              .fontSize(13).fontColor('#E6FFFFFF')
              .padding({ left: 12, right: 12, top: 6, bottom: 6 })
              .backgroundColor('#33FFFFFF')
              .borderRadius(14)
              .onClick(() => { this.showThemeSheet = true })
            Text('⟳').fontSize(20).fontColor('#FFFFFF')
              .margin({ left: 12 })
              .onClick(() => { this.refresh() })
          }
          .width('100%')
          .padding({ left: 20, right: 20, top: 10 })

          // 主温度
          Column({ space: 2 }) {
            Text(this.bundle == null ? '--' : this.bundle.now.temp)
              .fontSize(78).fontWeight(FontWeight.Lighter).fontColor('#FFFFFF')
            Text(this.bundle == null ? '' : this.bundle.now.text)
              .fontSize(18).fontColor('#F2FFFFFF')
            Text(this.bundle == null ? '' :
              `体感 ${this.bundle.now.feelsLike}° · 湿度 ${this.bundle.now.humidity}% · ${this.bundle.now.windDir}${this.bundle.now.windScale}级`)
              .fontSize(12).fontColor('#D9FFFFFF').margin({ top: 4 })
          }
          .width('100%')
          .alignItems(HorizontalAlign.Center)
          .padding({ top: 18, bottom: 10 })

          // 逐时
          this.HourlyCard()
          // 多日
          this.DailyCard()
          // 空气质量
          this.AirCard()
          // AI 建议
          this.AdviceCard()
          // 观景
          this.GlowCard()

          Blank().height(96)
        }
        .width('100%')
      }
      .scrollBar(BarState.Off)
      .width('100%')
      .height('100%')

      // 底栏
      Row() {
        this.TabItem('天气', true)
        this.TabItem('城市', false, () => { router.pushUrl({ url: 'pages/CityManage' }) })
        this.TabItem('设置', false, () => { router.pushUrl({ url: 'pages/Settings' }) })
        this.TabItem('关于', false, () => { router.pushUrl({ url: 'pages/About' }) })
      }
      .width('92%')
      .height(58)
      .backgroundColor('#26FFFFFF')
      .backdropBlur(24)
      .borderRadius(22)
      .position({ x: '4%', y: '92%' })
      .justifyContent(FlexAlign.SpaceAround)

      if (this.showThemeSheet) {
        Column() {
          Text('界面主题').fontSize(16).fontColor('#FFFFFF').margin({ bottom: 12 })
          ForEach(THEME_NAMES, (name: string, i: number) => {
            Row() {
              Text(name).fontSize(15).fontColor('#FFFFFF').layoutWeight(1)
              if (THEME_KEYS[i] === this.themeKey) {
                Text('✓').fontSize(16).fontColor('#8FE3C8')
              }
            }
            .width('100%').padding({ left: 18, right: 18, top: 12, bottom: 12 })
            .backgroundColor(THEME_KEYS[i] === this.themeKey ? '#22FFFFFF' : Color.Transparent)
            .onClick(() => {
              this.themeKey = THEME_KEYS[i]
              this.themeName = name
              Prefs.setTheme(THEME_KEYS[i])
              this.showThemeSheet = false
              this.draw()
            })
          }, (name: string) => name)
          Text('取消').fontSize(14).fontColor('#B3FFFFFF').margin({ top: 10 })
            .onClick(() => { this.showThemeSheet = false })
        }
        .width('86%')
        .padding({ top: 18, bottom: 18 })
        .backgroundColor('#E6101820')
        .backdropBlur(30)
        .borderRadius(24)
        .position({ x: '7%', y: '26%' })
      }
    }
    .width('100%')
    .height('100%')
    .backgroundColor('#101820')
  }

  @Builder
  TabItem(label: string, active: boolean, action?: () => void) {
    Column() {
      Text(label).fontSize(13).fontColor(active ? '#FFFFFF' : '#99FFFFFF')
    }
    .onClick(() => { if (action != null) action() })
  }

  @Builder
  GlassCard() {
    Column() {
    }
    .width('100%')
    .borderRadius(20)
    .backgroundColor('#1FFFFFFF')
    .backdropBlur(22)
    .border({ width: 1, color: '#22FFFFFF' })
  }

  @Builder
  HourlyCard() {
    Column({ space: 10 }) {
      Row() {
        Text('逐时预报').fontSize(13).fontColor('#E6FFFFFF').layoutWeight(1)
        Text('24 小时').fontSize(11).fontColor('#99FFFFFF')
      }
      if (this.bundle != null) {
        Scroll() {
          Row({ space: 18 }) {
            ForEach(this.bundle.hourly.slice(0, 12), (it: HourlyItem) => {
              Column({ space: 6 }) {
                Text(it.time).fontSize(11).fontColor('#B3FFFFFF')
                Text(`${it.temp}°`).fontSize(17).fontColor('#FFFFFF')
                Text(it.text).fontSize(10).fontColor('#99FFFFFF')
              }.alignItems(HorizontalAlign.Center)
            }, (it: HourlyItem) => it.time)
          }
        }
        .scrollable(ScrollDirection.Horizontal)
        .scrollBar(BarState.Off)
      }
    }
    .padding(16)
    .width('92%')
    .borderRadius(20)
    .backgroundColor('#1FFFFFFF')
    .backdropBlur(22)
    .border({ width: 1, color: '#22FFFFFF' })
  }

  @Builder
  DailyCard() {
    Column({ space: 10 }) {
      Text('多日预报').fontSize(13).fontColor('#E6FFFFFF').width('100%')
      if (this.bundle != null) {
        ForEach(this.bundle.daily.slice(0, 7), (d: DailyItem, i: number) => {
          Row() {
            Text(i === 0 ? '今天' : d.date.substring(5)).fontSize(12).fontColor('#CCFFFFFF').width('22%')
            Text(d.textDay).fontSize(12).fontColor('#99FFFFFF').width('26%')
            Text(`${d.tempMin}° / ${d.tempMax}°`).fontSize(12).fontColor('#FFFFFF').layoutWeight(1)
          }
          .width('100%')
          .padding({ top: 4, bottom: 4 })
        }, (d: DailyItem) => d.date)
      }
    }
    .padding(16)
    .width('92%')
    .borderRadius(20)
    .backgroundColor('#1FFFFFFF')
    .backdropBlur(22)
    .border({ width: 1, color: '#22FFFFFF' })
  }

  @Builder
  AirCard() {
    Column({ space: 8 }) {
      Row() {
        Text('空气质量').fontSize(13).fontColor('#E6FFFFFF').layoutWeight(1)
        Text('优').fontSize(12).fontColor('#8FE3C8')
      }
      Text('PM2.5 18 · PM10 32 · O₃ 76')
        .fontSize(12).fontColor('#B3FFFFFF')
    }
    .padding(16).width('92%').borderRadius(20)
    .backgroundColor('#1FFFFFFF').backdropBlur(22)
    .border({ width: 1, color: '#22FFFFFF' })
  }

  @Builder
  AdviceCard() {
    Column({ space: 8 }) {
      Text('AI 天气助手').fontSize(13).fontColor('#E6FFFFFF').width('100%')
      Text(DailyBriefing.advice(this.bundle, this.hour))
        .fontSize(13).fontColor('#F2FFFFFF').lineHeight(20)
    }
    .padding(16).width('92%').borderRadius(20)
    .backgroundColor('#1FFFFFFF').backdropBlur(22)
    .border({ width: 1, color: '#22FFFFFF' })
  }

  @Builder
  GlowCard() {
    Column({ space: 6 }) {
      Text('朝霞 / 晚霞观景').fontSize(13).fontColor('#E6FFFFFF').width('100%')
      Text(DailyBriefing.glow(this.bundle, this.hour))
        .fontSize(12).fontColor('#CCFFFFFF').lineHeight(18)
    }
    .padding(16).width('92%').borderRadius(20)
    .backgroundColor('#1FFFFFFF').backdropBlur(22)
    .border({ width: 1, color: '#22FFFFFF' })
  }
}
