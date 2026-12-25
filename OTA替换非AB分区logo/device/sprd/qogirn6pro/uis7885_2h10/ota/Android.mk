LOCAL_PATH := $(call my-dir)
# LOCAL_PATH is overwritten by later Android.mk; freeze it for recipe use.
OTA_BOOT_LOGO_MK_DIR := $(LOCAL_PATH)

# OTA boot logo MUST come from this BMP (same as PAC aoro_logo).
# Do NOT use out/.../logo.bin from bmp_file_* ¡ª that is a different image set.
OTA_BOOT_LOGO_BMP := vendor/sprd/release/bmp/unisoc_bmp/unisoc_FHD_1200_1920.bmp
OTA_BOOT_LOGO_GEN := $(TARGET_OUT_INTERMEDIATES)/OTA_BOOT_LOGO/ota_logo.bin
OTA_BOOT_LOGO_PY := $(OTA_BOOT_LOGO_MK_DIR)/mk_ota_logo.py

$(OTA_BOOT_LOGO_GEN): $(OTA_BOOT_LOGO_BMP) $(OTA_BOOT_LOGO_PY)
	@echo "Generating OTA logo.bin from $(OTA_BOOT_LOGO_BMP)"
	@mkdir -p $(dir $@)
	(python3 $(OTA_BOOT_LOGO_PY) -i $(OTA_BOOT_LOGO_BMP) -o $@ --frames 4) || \
	(python $(OTA_BOOT_LOGO_PY) -i $(OTA_BOOT_LOGO_BMP) -o $@ --frames 4)

include $(CLEAR_VARS)
LOCAL_MODULE := ota_logo
LOCAL_MODULE_CLASS := ETC
LOCAL_MODULE_TAGS := optional
LOCAL_MODULE_PATH := $(TARGET_OUT_PRODUCT)/etc
LOCAL_MODULE_STEM := ota_logo
LOCAL_MODULE_SUFFIX := .bin
LOCAL_PREBUILT_MODULE_FILE := $(OTA_BOOT_LOGO_GEN)
include $(BUILD_PREBUILT)

include $(CLEAR_VARS)
LOCAL_MODULE := update_boot_logo
LOCAL_MODULE_CLASS := EXECUTABLES
LOCAL_MODULE_TAGS := optional
LOCAL_MODULE_PATH := $(TARGET_OUT_PRODUCT)/bin
LOCAL_SRC_FILES := update_boot_logo.sh
include $(BUILD_PREBUILT)
