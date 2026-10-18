package com.oplus.weathereffect.fsm;

import com.oplus.weathereffect.WeatherEffectViewInterface;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public abstract class FSMState {
    public FSMManager mFSMManager;
    public StateID mNextStateID = StateID.NULL_STATE;
    public final StateID mStateID;
    public WeatherEffectViewInterface mView;

    public enum StateID {
        NULL_STATE,
        IDLE_STATE,
        WEATHER_UPDATE_STATE
    }

    public abstract void doBeforeEnterState();

    public abstract void doBeforeLeaveState();

    public abstract void stateTransition(boolean z);

    public abstract void update();

    public FSMState(FSMManager fSMManager, WeatherEffectViewInterface weatherEffectViewInterface, StateID stateID) {
        this.mFSMManager = fSMManager;
        this.mView = weatherEffectViewInterface;
        this.mStateID = stateID;
    }
}
