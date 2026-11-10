import router from '@ohos.router';
import { Prefs } from '../service/Prefs';
import { WeatherService } from '../service/WeatherService';

@Entry
@Component
struct CityManage {
  @State cities: string[] = []
  @State showSearch: boolean = false
  @State keyword: string = ''
  @State results: string[] = []

  aboutToAppear(): void {
    this.cities = Prefs.cities()
  }

  build() {
    Column({ space: 12 }) {
      Row() {
        Text('‹').fontSize(26).fontColor('#FFFFFF').onClick(() => router.back())
        Text('城市管理').fontSize(18).fontColor('#FFFFFF').margin({ left: 12 }).layoutWeight(1)
        Text('+').fontSize(22).fontColor('#FFFFFF').onClick(() => { this.showSearch = !this.showSearch })
      }
      .width('100%').padding({ left: 16, right: 16, top: 12 })

      if (this.showSearch) {
        Row({ space: 8 }) {
          TextInput({ placeholder: '输入城市名' })
            .layoutWeight(1).height(40).backgroundColor('#22FFFFFF').fontColor('#FFFFFF')
            .onChange((v: string) => { this.keyword = v })
          Text('搜索').fontSize(14).fontColor('#FFFFFF')
            .onClick(async () => {
              this.results = await WeatherService.searchCity(this.keyword)
            })
        }.width('92%')
        ForEach(this.results, (r: string) => {
          Text(r.split('|')[0]).fontSize(13).fontColor('#FFFFFF').width('88%')
            .padding(8).onClick(() => {
              const list = this.cities.slice()
              list.push(r)
              this.cities = list
              Prefs.setCities(list)
              this.showSearch = false
            })
        }, (r: string) => r)
      }

      List({ space: 10 }) {
        ForEach(this.cities, (c: string) => {
          ListItem() {
            Row() {
              Column({ space: 4 }) {
                Text(c.split('|')[0]).fontSize(16).fontColor('#FFFFFF')
                Text('实时天气').fontSize(11).fontColor('#99FFFFFF')
              }.alignItems(HorizontalAlign.Start).layoutWeight(1)
              Text('›').fontSize(18).fontColor('#99FFFFFF')
            }
            .padding(16).width('100%')
            .backgroundColor('#1FFFFFFF')
            .borderRadius(18)
          }
          .onClick(() => {
            const parts = c.split('|')
            Prefs.setCurrentCity(parts[0])
            Prefs.put('current_city_id', parts.length > 1 ? parts[1] : '101010100')
            router.back()
          })
        }, (c: string) => c)
      }
      .width('92%').layoutWeight(1)
    }
    .width('100%').height('100%')
    .padding({ top: 8 })
    .backgroundColor('#101820')
  }

}
