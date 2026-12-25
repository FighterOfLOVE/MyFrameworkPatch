BOARD_HAVE_SPRD_WCN_COMBO ?= marlin3_lite
BOARD_HAVE_SPRD_WCN_BRANCH := marlin3_20a_rls2

BOARD_SPRD_WCN_SOCKET :=

#Loss of SHARED_LIBRARIES when compiling project ums9620, or you can set ALLOW_MISSING_DEPENDENCIES:=true
TARGET_HAS_AUTOTEST := false

# support gnss hidl
SPRD_MODULES_GNSS3 := true
SUPPORT_GNSS_HARDWARE := true
SPRD_MODULES_NAVC_PATH := lite

# ssi
# 1. unisoc ssi design in device/sprd/mpool/module/ssi/whitelists.mk
#    will be in charge of system/ generated mandatory with a whitelists list
#    only files in the whitelists can be build pass otherwise fail
# 2. in haps/zebu tiny android we don't need ssi mechanism
SKIP_API_AUDIT := true
SKIP_SSI_EXT_AUDIT := true

PRODUCT_PROPERTY_OVERRIDES += ro.config.media_vol_steps=18

PRODUCT_COPY_FILES += device/sprd/qogirn6pro/uis7885_2h10/product/bt_configure_pskey.ini:wlanparam/bt_configure_pskey.ini
PRODUCT_COPY_FILES += device/sprd/qogirn6pro/uis7885_2h10/product/bt_configure_rf.ini:wlanparam/bt_configure_rf.ini
PRODUCT_COPY_FILES += device/sprd/qogirn6pro/uis7885_2h10/product/fm_board_config.ini:wlanparam/fm_board_config.ini
PRODUCT_COPY_FILES += device/sprd/qogirn6pro/uis7885_2h10/product/wifi_board_config.ini:wlanparam/wifi_board_config.ini

PRODUCT_COPY_FILES += device/sprd/qogirn6pro/uis7885_2h10/product/uis7885_2h10_native/bootanimation.zip:product/media/bootanimation.zip
PRODUCT_COPY_FILES += device/sprd/qogirn6pro/uis7885_2h10/product/uis7885_2h10_native/shutdownanimation.zip:product/media/shutdownanimation.zip

PRODUCT_COPY_FILES += device/sprd/qogirn6pro/uis7885_2h10/product/uis7885_2h10_native/chipone_firmware.bin:vendor/firmware/chipone_firmware.bin
PRODUCT_COPY_FILES += device/sprd/qogirn6pro/uis7885_2h10/product/uis7885_2h10_native/Jadard_firmware.bin:vendor/firmware/Jadard_firmware.bin

# ------------------- focal fingerprint begin ---------------------
PRODUCT_COPY_FILES += \
vendor/sprd/partner/focaltech/libs/libfingerprint.default.so:vendor/lib64/hw/fingerprint.default.so
PRODUCT_COPY_FILES += \
vendor/sprd/partner/focaltech/libs/ff_ta.elf:vendor/bin/ff_ta.elf
PRODUCT_COPY_FILES+=\
vendor/sprd/partner/focaltech/libs/vendor.focaltech.hardware.biometrics.fingerprint@1.0-service:vendor/bin/hw/vendor.focaltech.hardware.biometrics.fingerprint@1.0-service
PRODUCT_COPY_FILES+=\
vendor/sprd/partner/focaltech/libs/vendor.focaltech.hardware.biometrics.fingerprint@1.0-service.rc:vendor/etc/init/vendor.focaltech.hardware.biometrics.fingerprint@1.0-service.rc
# ------------------- focal fingerprint end ---------------------

TARGET_HAS_LIBCAMERA := true
#HALO_SUPPORT := true
$(call md-disable, app/dreamfmradio)

PRODUCT_PACKAGES_REMOVE += \
        DreamFMRadioPrebuilt

# Add MultiUser
PRODUCT_PACKAGES += MultiuserOverlays \
                    NGPS \
                    PDA_FactoryMode \
                    IflytekInputmethod \
                    ICE \
                    fpsensormmitest \
                    phonemanager

include vendor/samsung_slsi/nfc/bringup/BoardConfig-nfc.mk
$(call inherit-product-if-exists, vendor/samsung_slsi/nfc/bringup/device-nfc.mk)


#fota start
FOTA_SUPPORT=true
FOTA_WITH_ICON=true
FOTA_SUPPORT_OVERLAY=false
#fota end

#fota start
ifeq ($(strip $(FOTA_SUPPORT)), true)
PRODUCT_PACKAGES += FotaApp
endif
ifeq ($(strip $(FOTA_SUPPORT_OVERLAY)), true)
PRODUCT_PACKAGES += FotaOverlay
endif
#fota end

PRODUCT_CHARACTERISTICS := tablet
PRODUCT_PROPERTY_OVERRIDES += persist.default.rotation=3

PRODUCT_PACKAGES += update_boot_logo ota_logo
AB_OTA_POSTINSTALL_CONFIG += \
    RUN_POSTINSTALL_product=true \
    POSTINSTALL_PATH_product=bin/update_boot_logo \
    FILESYSTEM_TYPE_product=$(BOARD_PRODUCTIMAGE_FILE_SYSTEM_TYPE) \
    POSTINSTALL_OPTIONAL_product=true
