package com.oplus.vfxsdk.naive.coe.engine.Event;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/* loaded from: classes.dex */
public class EventCenter {
    private static final String TAG = "EventCenter";
    private static final List<Listener> listeners = new CopyOnWriteArrayList();
    private static Handler eventCenterHandler = null;
    private static HandlerThread eventCenterThread = null;
    private static final Object lck = new Object();

    /* loaded from: classes.dex */
    public interface Listener {
        void onEventReceived(Event event);
    }

    public static void addListener(Listener listener) {
        List<Listener> list;
        synchronized (lck) {
            try {
                list = listeners;
                if (list.isEmpty()) {
                    init();
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        list.add(listener);
    }

    public static void removeListener(Listener listener) {
        List<Listener> list = listeners;
        list.remove(listener);
        synchronized (lck) {
            try {
                if (list.isEmpty()) {
                    destroy();
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public static void removeAllListener() {
        listeners.clear();
        destroy();
    }

    public static void init() {
        synchronized (lck) {
            try {
                HandlerThread handlerThread = eventCenterThread;
                if (handlerThread != null) {
                    if (handlerThread.isAlive()) {
                        if (eventCenterThread.getLooper() == null) {
                        }
                    }
                }
                HandlerThread handlerThread2 = new HandlerThread(TAG);
                eventCenterThread = handlerThread2;
                handlerThread2.start();
                eventCenterHandler = new EventHandler(eventCenterThread.getLooper());
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public static void destroy() {
        synchronized (lck) {
            try {
                List<Listener> list = listeners;
                if (list.isEmpty()) {
                    Handler handler = eventCenterHandler;
                    if (handler != null) {
                        handler.removeCallbacksAndMessages(null);
                        eventCenterHandler = null;
                    }
                    HandlerThread handlerThread = eventCenterThread;
                    if (handlerThread != null) {
                        handlerThread.quitSafely();
                        eventCenterThread = null;
                    }
                    list.clear();
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public static void postEvent(Event event) {
        synchronized (lck) {
            try {
                Handler handler = eventCenterHandler;
                if (handler == null) {
                    return;
                }
                Message.obtain(handler, event.type, event).sendToTarget();
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public static void sendEvent(Event event) {
        synchronized (lck) {
            try {
                if (eventCenterHandler == null) {
                    return;
                }
                ArrayList arrayList = new ArrayList(listeners);
                int size = arrayList.size();
                int i = 0;
                while (i < size) {
                    Object obj = arrayList.get(i);
                    i++;
                    ((Listener) obj).onEventReceived(event);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void handleMessage(Message message) {
        Iterator<Listener> it = listeners.iterator();
        while (it.hasNext()) {
            it.next().onEventReceived((Event) message.obj);
        }
    }

    /* loaded from: classes.dex */
    public static class EventHandler extends Handler {
        public EventHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message message) {
            EventCenter.handleMessage(message);
        }
    }
}
