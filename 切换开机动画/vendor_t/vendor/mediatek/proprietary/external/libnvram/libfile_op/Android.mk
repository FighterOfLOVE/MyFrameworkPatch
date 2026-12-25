LOCAL_PATH:=$(call my-dir)
include $(CLEAR_VARS)
#LOCAL_ARM_MODE:=arm
LOCAL_SHARED_LIBRARIES:= libc libcutils libnvram liblog
LOCAL_SRC_FILES:= \
	libfile_op.c
LOCAL_C_INCLUDES:=\
	$(MTK_PATH_SOURCE)/external/nvram/libnvram \
	$(MTK_PATH_SOURCE)/external/nvram/libfile_op \

# below chips are before MT6755 & MT6797 and have no write protection for ppl dm
ifeq (,$(filter MT6572 MT6580 MT6582 MT6592 MT6735 MT6752 MT6795,$(MTK_PLATFORM)))
ifneq ($(filter no false 0,$(strip $(KTE_MMI_BOOT_SWITCH))),)
    LOCAL_CFLAGS += -DMTK_WRITE_ON_PROTECTION
endif
endif

LOCAL_MODULE:=libfile_op
LOCAL_PROPRIETARY_MODULE := true
LOCAL_MODULE_OWNER := mtk
LOCAL_MODULE_TAGS := optional
LOCAL_PRELINK_MODULE:= false
include $(MTK_SHARED_LIBRARY)

