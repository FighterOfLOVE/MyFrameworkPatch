#############################################
LOCAL_PATH:= $(call my-dir)
MTK_LOGO_PATH:=vendor/mediatek/proprietary/bootable/bootloader/lk/dev/logo
include $(CLEAR_VARS)
TARGETOUT=$(TARGET_OUT)/..
$(shell $(LOCAL_PATH)/apk_to_dir.sh $(LOCAL_PATH)/app $(TARGETOUT) $(TARGET_CPU_ABI_LIST) $(MTK_TARGET_PROJECT) $(strip $(BUILD_GMS)) $(LOCAL_PATH)/../prebuilts/sdk/tools/linux/bin/aapt )
ifneq (,$(wildcard $(LOCAL_PATH)/system/media))
$(shell  \
if [ ! -d $(dir $(TARGETOUT)/system/media/) ]; then mkdir -p $(dir $(TARGETOUT)/system/media/); fi;\)
$(shell  \
  cp -af $(LOCAL_PATH)/system/media/* $(TARGETOUT)/system/media/; \)
endif
ifneq (,$(wildcard $(LOCAL_PATH)/logo/bootlogo.bmp))
$(shell  \
  cp -af $(LOCAL_PATH)/logo/bootlogo.bmp $(MTK_LOGO_PATH)/$(BOOT_LOGO)/$(BOOT_LOGO)_uboot.bmp; \)
$(shell  \
  cp -af $(LOCAL_PATH)/logo/bootlogo.bmp $(MTK_LOGO_PATH)/$(BOOT_LOGO)/$(BOOT_LOGO)_kernel.bmp; \)
endif

ifneq (,$(wildcard $(LOCAL_PATH)/data/media/0))
$(shell  \
if [ ! -d $(dir $(TARGETOUT)/data/media/0/) ]; then mkdir -p $(dir $(TARGETOUT)/data/media/0/); fi;\
)
$(shell  \
  cp -af $(LOCAL_PATH)/data/media/0/* $(TARGETOUT)/data/media/0/; \
)
endif

ifneq (,$(wildcard $(LOCAL_PATH)/data/app))
$(shell  \
if [ ! -d $(dir $(TARGETOUT)/data/app/) ]; then mkdir -p $(dir $(TARGETOUT)/data/app/); fi;\
)
$(shell  \
  cp -af $(LOCAL_PATH)/data/app/* $(TARGETOUT)/data/app/; \
)
endif


ifneq (,$(wildcard $(LOCAL_PATH)/system/extra))
$(shell  \
if [ ! -d $(dir $(TARGETOUT)/system/extra/) ]; then mkdir -p $(dir $(TARGETOUT)/system/extra/); fi;\
)
$(shell  \
if [ ! -d $(dir $(TARGETOUT)/data/media/0/) ]; then mkdir -p $(dir $(TARGETOUT)/data/media/0/); fi;\
)
$(shell  \
  cp -af $(LOCAL_PATH)/system/extra/* $(TARGETOUT)/system/extra/; \
 # cp -af $(LOCAL_PATH)/system/extra/* $(TARGETOUT)/data/media/0/; \
)
endif

ifneq (,$(wildcard $(LOCAL_PATH)/system/extra1))
$(shell  \
if [ ! -d $(dir $(TARGETOUT)/system/extra1/) ]; then mkdir -p $(dir $(TARGETOUT)/system/extra1/); fi;\
)
$(shell  \
  cp -af $(LOCAL_PATH)/system/extra1/* $(TARGETOUT)/system/extra1/; \
)
endif

ifneq (,$(wildcard $(LOCAL_PATH)/system/extra2))
$(shell  \
if [ ! -d $(dir $(TARGETOUT)/system/extra2/) ]; then mkdir -p $(dir $(TARGETOUT)/system/extra2/); fi;\
)
$(shell  \
  cp -af $(LOCAL_PATH)/system/extra2/* $(TARGETOUT)/system/extra2/; \
)
endif

ifneq (,$(wildcard $(LOCAL_PATH)/system/lib))
$(shell  \
if [ ! -d $(dir $(TARGETOUT)/system/lib/) ]; then mkdir -p $(dir $(TARGETOUT)/system/lib/); fi;\
)
$(shell  \
  cp -af $(LOCAL_PATH)/system/lib/* $(TARGETOUT)/system/lib/; \
)
endif
ifneq (,$(wildcard $(LOCAL_PATH)/system/lib64))
$(shell  \
if [ ! -d $(dir $(TARGETOUT)/system/lib64/) ]; then mkdir -p $(dir $(TARGETOUT)/system/lib64/); fi;\
)
$(shell  \
  cp -af $(LOCAL_PATH)/system/lib64/* $(TARGETOUT)/system/lib64/; \
)
endif
