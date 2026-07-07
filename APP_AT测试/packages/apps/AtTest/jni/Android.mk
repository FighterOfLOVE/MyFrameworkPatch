LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)

FREETYPE_SRC_PATH := $(LOCAL_PATH)

LOCAL_HEADER_LIBRARIES := jni_headers

LOCAL_CFLAGS += -Wno-unused-parameter


LOCAL_MODULE := libjssc

LOCAL_SRC_FILES := jssc.cpp

LOCAL_LDLIBS := -ldl -llog

include $(BUILD_SHARED_LIBRARY)

