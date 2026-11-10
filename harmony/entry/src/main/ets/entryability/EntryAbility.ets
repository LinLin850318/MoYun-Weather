import UIAbility from '@ohos.app.ability.UIAbility';
import window from '@ohos.window';
import Want from '@ohos.app.ability.Want';
import AbilityConstant from '@ohos.app.ability.AbilityConstant';
import { Prefs } from '../service/Prefs';

export default class EntryAbility extends UIAbility {
  onCreate(want: Want, launchParam: AbilityConstant.LaunchParam): void {
    Prefs.init(this.context)
  }

  onWindowStageCreate(windowStage: window.WindowStage): void {
    // 全屏沉浸：状态栏与导航栏透明，背景直接铺到屏幕边缘，与 Android 版沉浸效果一致
    windowStage.getMainWindow().then((win: window.Window) => {
      win.setWindowLayoutFullScreen(true)
      win.setWindowSystemBarEnable([])
    })
    windowStage.loadContent('pages/Index', (err, data) => {
      if (err.code) return
    })
  }

  onDestroy(): void {}

  onForeground(): void {}

  onBackground(): void {}
}
