package com.oplus.weathereffect.fsm;

import com.oplus.weathereffect.Debugger;
import com.oplus.weathereffect.Period;
import com.oplus.weathereffect.WeatherEffectViewInterface;
import com.oplus.weathereffect.WeatherUpdateParams;
import com.oplus.weathereffect.fsm.FSMState;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class IdleState extends FSMState {
    @Override // com.oplus.weathereffect.fsm.FSMState
    public void doBeforeEnterState() {
    }

    @Override // com.oplus.weathereffect.fsm.FSMState
    public void doBeforeLeaveState() {
    }

    @Override // com.oplus.weathereffect.fsm.FSMState
    public void update() {
    }

    public IdleState(FSMManager fSMManager, WeatherEffectViewInterface weatherEffectViewInterface) {
        super(fSMManager, weatherEffectViewInterface, FSMState.StateID.IDLE_STATE);
        Debugger.d("IdleState", "Create");
    }

    @Override // com.oplus.weathereffect.fsm.FSMState
    public void stateTransition(boolean z) {
        Debugger.d("IdleState", "stateTransition()");
        if (checkWeatherNeedUpdate() || !z) {
            this.mFSMManager.doStateTransition(this.mStateID, FSMState.StateID.WEATHER_UPDATE_STATE);
        }
    }

    public boolean checkWeatherNeedUpdate() {
        WeatherUpdateParams weatherUpdateParams = this.mView.getWeatherUpdateParams();
        if (Period.checkDarkMode(Period.getPeriod(this.mView.getSrcAdditionInfo().getTimeInfo()), this.mView.isDarkMode()) != Period.checkDarkMode(Period.getPeriod(this.mView.getSrcAdditionInfo().getTimeInfo()), this.mView.isDarkMode()) || weatherUpdateParams.mTargetEffect != this.mView.getSrcEffectType() || !weatherUpdateParams.mTargetInfo.equals(this.mView.getSrcAdditionInfo())) {
            return true;
        }
        Debugger.d("checkWeatherNeedUpdate(), not need to update effect");
        return false;
    }
}
