ifndef MTK_PLATFORM_DIR
  ifneq ($(wildcard device/mediatek/$(MTK_PLATFORM)),)
    MTK_PLATFORM_DIR := $(MTK_PLATFORM)
  else
    MTK_PLATFORM_DIR := $(shell echo $(MTK_PLATFORM) | tr '[A-Z]' '[a-z]')
  endif
endif
#DEVICE_MANIFEST_FILE := $(strip $(DEVICE_MANIFEST_FILE))

ifndef MTK_TARGET_PROJECT
PRODUCT_BUILD_VENDOR_IMAGE := false
PRODUCT_BUILD_ODM_IMAGE := false
endif
PRODUCT_BUILD_BOOT_IMAGE := true
PRODUCT_BUILD_RECOVERY_IMAGE := true
PRODUCT_BUILD_USERDATA_IMAGE := true

ifneq ($(strip $(TARGET_BUILD_VARIANT)),user)
    PRODUCT_SET_DEBUGFS_RESTRICTIONS := false
endif

# Support 3 additional VNDK version(P, Q and R) before S for VF(GRF)
OVERRIDE_PRODUCT_EXTRA_VNDK_VERSIONS := 30

# At Q, AOSP supports XML audio policy configuration by default. May remove the option after Q
USE_XML_AUDIO_POLICY_CONF ?= 1

PRODUCT_OTA_ENFORCE_VINTF_KERNEL_REQUIREMENTS := false

ifeq ($(MTK_DYNAMIC_PARTITION_SUPPORT), yes)
PRODUCT_USE_DYNAMIC_PARTITIONS := true
endif

#MtkLatinIME
ifeq ($(strip $(MTK_BSP_PACKAGE)), yes)
    PRODUCT_PACKAGES += MtkLatinIME
endif

#MMProfile for display
ifneq ($(strip $(TARGET_BUILD_VARIANT)),user)
    PRODUCT_PACKAGES += mmp
endif

# MediaTek framework base modules
PRODUCT_PACKAGES += \
    mediatek-common \
    mediatek-framework \
    CustomPropInterface

#if telephony add on not support, no need to build in telephony add on framework jar
ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
    PRODUCT_PACKAGES += \
        mediatek-telephony-common \
        mediatek-telephony-base

    PRODUCT_BOOT_JARS_EXTRA += \
       mediatek-telephony-base \
       mediatek-telephony-common
endif

# HDMI modules
ifndef SYS_TARGET_PROJECT_FOLDER
    ifeq ($(strip $(MSSI_MTK_HDMI_SUPPORT)), yes)
        PRODUCT_PACKAGES += \
            hdmimanager \
            libjni_hdmi
        PRODUCT_BOOT_JARS_EXTRA += hdmimanager
    endif
else
    ifeq ($(strip $(MSSI_MTK_HDMI_SUPPORT)), yes)
        PRODUCT_PACKAGES += \
            hdmimanager \
            libjni_hdmi
        PRODUCT_BOOT_JARS_EXTRA += hdmimanager
    endif
endif


# touch filter
PRODUCT_PACKAGES += libtouchfilter

#Touch ll
ifneq ($(wildcard vendor/mediatek/proprietary/external/tboost_s/tll)),)
  PRODUCT_PACKAGES += libtouch_ll
endif
ifneq ($(wildcard vendor/mediatek/kernel_modules/mtk_input/touchkey),)
  PRODUCT_PACKAGES += libthp_key_system
endif


# Mediatek default Fwk plugin always compile as per MPlugin new design
PRODUCT_PACKAGES += \
    FwkPlugin

ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
# Override the PRODUCT_BOOT_JARS_EXTRA to include the MediaTek system base modules for global access
PRODUCT_BOOT_JARS_EXTRA += \
    mediatek-common \
    mediatek-framework
endif

# Telephony
PRODUCT_COPY_FILES += device/mediatek/config/apns-conf.xml:system/etc/apns-conf.xml:mtk
#PRODUCT_COPY_FILES += device/mediatek/config/vendor-apns-conf.xml:$(TARGET_COPY_OUT_VENDOR)/etc/vendor-apns-conf.xml:mtk
PRODUCT_COPY_FILES += $(LOCAL_PATH)/spn-conf.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/spn-conf.xml:mtk
PRODUCT_COPY_FILES += $(LOCAL_PATH)/nr-city.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/nr-city.xml:mtk

# Graphic Extension Deployment
PRODUCT_PACKAGES += libged_sys
PRODUCT_PACKAGES += libged_kpi

# Common overlay moved from project device.mk
PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/sd_in_ex_otg
ifdef OPTR_SPEC_SEG_DEF
  ifneq ($(strip $(OPTR_SPEC_SEG_DEF)),NONE)
    OPTR := $(word 1,$(subst _,$(space),$(OPTR_SPEC_SEG_DEF)))
    SPEC := $(word 2,$(subst _,$(space),$(OPTR_SPEC_SEG_DEF)))
    SEG  := $(word 3,$(subst _,$(space),$(OPTR_SPEC_SEG_DEF)))
    PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/operator/$(OPTR)/$(SPEC)/$(SEG)
  endif
endif

PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/navbar

# AGO
$(call inherit-product-if-exists, $(LOCAL_PATH)/ago/device.mk)


RAT_CONFIG := $(strip $(MTK_PROTOCOL1_RAT_CONFIG))
ifneq (,$(RAT_CONFIG))
  #PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_protocol1_rat_config=$(RAT_CONFIG)
  ifneq (,$(findstring C,$(RAT_CONFIG)))
    # C2K is supported
    RAT_CONFIG_C2K_SUPPORT=yes
  endif
  ifneq (,$(findstring L,$(RAT_CONFIG)))
    # LTE is supported
    RAT_CONFIG_LTE_SUPPORT=yes
  endif
endif

## For C2K CDMA feature file
#ifeq ($(strip $(RAT_CONFIG_C2K_SUPPORT)),yes)
#PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.telephony.cdma.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.telephony.cdma.xml
#endif

#ifeq ($(strip $(MTK_TELEPHONY_FEATURE_SWITCH_DYNAMICALLY)), yes)
#    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_telephony_switch=1
#endif
#
#ifeq ($(strip $(MTK_MCF_SUPPORT)), yes)
#    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_mcf_support=1
#endif
#
#ifeq ($(strip $(MTK_MP2_PLAYBACK_SUPPORT)), yes)
#    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_support_mp2_playback=1
#endif
#

#MTB
PRODUCT_PACKAGES += mtk_setprop

# AOSP ION DEBUG
PRODUCT_PACKAGES += dmabuf_dump

#MMS
ifeq ($(strip $(MTK_BASIC_PACKAGE)), yes)
    ifndef MTK_TB_WIFI_3G_MODE
        PRODUCT_PACKAGES += messaging
    else
        ifeq ($(strip $(MTK_TB_WIFI_3G_MODE)), 3GDATA_SMS)
            PRODUCT_PACKAGES += messaging
        endif
    endif
endif

ifeq ($(strip $(MTK_BSP_PACKAGE)), yes)
    ifndef MTK_TB_WIFI_3G_MODE
        PRODUCT_PACKAGES += messaging
    else
        ifeq ($(strip $(MTK_TB_WIFI_3G_MODE)), 3GDATA_SMS)
            PRODUCT_PACKAGES += messaging
        endif
    endif
endif

ifdef MSSI_MTK_OVERRIDES_APKS
    ifeq ($(strip $(MSSI_MTK_OVERRIDES_APKS)), yes)
        # If telephony add on is supported, add it into Product packages
        ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
         ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
            ifndef MTK_TB_WIFI_3G_MODE
                PRODUCT_PACKAGES += MtkMms
                PRODUCT_PACKAGES += MtkMmsAppService
            else
                ifeq ($(strip $(MTK_TB_WIFI_3G_MODE)), 3GDATA_SMS)
                    PRODUCT_PACKAGES += MtkMms
                    PRODUCT_PACKAGES += MtkMmsAppService
                endif
            endif
         else
             PRODUCT_PACKAGES += messaging
         endif
        endif
    else
       ifeq ($(strip $(MTK_BSP_PACKAGE)), yes)
           ifndef MTK_TB_WIFI_3G_MODE
               PRODUCT_PACKAGES += messaging
           else
               ifeq ($(strip $(MTK_TB_WIFI_3G_MODE)), 3GDATA_SMS)
                   PRODUCT_PACKAGES += messaging
               endif
           endif
      endif
    endif
else
    # If telephony add on is supported, add it into Product packages
    ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
     ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
        ifndef MTK_TB_WIFI_3G_MODE
            PRODUCT_PACKAGES += MtkMms
            PRODUCT_PACKAGES += MtkMmsAppService
        else
            ifeq ($(strip $(MTK_TB_WIFI_3G_MODE)), 3GDATA_SMS)
                PRODUCT_PACKAGES += MtkMms
                PRODUCT_PACKAGES += MtkMmsAppService
            endif
        endif
     else
         PRODUCT_PACKAGES += messaging
     endif
    endif
endif

ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
    PRODUCT_PACKAGES += MtkBrowser
endif

# Telephony Setting Service AOSP code will be replaced by MTK
ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
    ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
        ifneq ($(wildcard vendor/mediatek/proprietary/packages/services/Telephony/Android.bp),)
            PRODUCT_PACKAGES += MtkTeleService
        endif
    endif
endif

#ifeq ($(strip $(MTK_NUM_MODEM_PROTOCOL)), 1)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.num_md_protocol=1
#endif
#ifeq ($(strip $(MTK_NUM_MODEM_PROTOCOL)), 2)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.num_md_protocol=2
#endif
#ifeq ($(strip $(MTK_NUM_MODEM_PROTOCOL)), 3)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.num_md_protocol=3
#endif
#ifeq ($(strip $(MTK_NUM_MODEM_PROTOCOL)), 4)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.num_md_protocol=4
#endif

# Telephony begin
#ifeq ($(strip $(MTK_TC1_COMMON_SERVICE)), yes)
#    ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), ss)
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_tc1_ss.xml
#    endif
#    ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), dsds)
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_tc1_dsds.xml
#    endif
#    ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), dsda)
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_tc1_dsds.xml
#    endif
#    ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), tsts)
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_tc1_tsts.xml
#    endif
#    ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), qsqs)
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_tc1_qsqs.xml
#    endif
#else
#    ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), ss)
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_ss.xml
#    endif
#    ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), dsds)
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_dsds.xml
#    endif
#    ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), dsda)
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_dsds.xml
#    endif
#    ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), tsts)
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_tsts.xml
#    endif
#    ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), qsqs)
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_qsqs.xml
#    endif
#endif

PRODUCT_COPY_FILES += $(LOCAL_PATH)/TelephonyLog_dynamic.xml:system/etc/TelephonyLog_dynamic.xml:mtk

# add radioconfig
#DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_radioconfig.xml

#copy to telephony HIDL to /odm/etc/vintf/
#ifeq ($(strip $(TARGET_COPY_OUT_ODM)),yes)
#mtk_target_copy_out_odm := odm
#else ifeq ($(strip $(TARGET_COPY_OUT_ODM)),no)
#mtk_target_copy_out_odm := vendor/odm
#else
#mtk_target_copy_out_odm := $(strip $(TARGET_COPY_OUT_ODM))
#endif
#PRODUCT_COPY_FILES += $(LOCAL_PATH)/project_manifest/manifest_ss.xml:$(mtk_target_copy_out_odm)/etc/vintf/manifest_ss.xml:mtk
#PRODUCT_COPY_FILES += $(LOCAL_PATH)/project_manifest/manifest_dsds.xml:$(mtk_target_copy_out_odm)/etc/vintf/manifest_dsds.xml:mtk
#PRODUCT_COPY_FILES += $(LOCAL_PATH)/project_manifest/manifest_tsts.xml:$(mtk_target_copy_out_odm)/etc/vintf/manifest_tsts.xml:mtk
#PRODUCT_COPY_FILES += $(LOCAL_PATH)/project_manifest/manifest_qsqs.xml:$(mtk_target_copy_out_odm)/etc/vintf/manifest_qsqs.xml:mtk

# callbackclient
#ifeq ($(strip $(MTK_CAM_MMSDK_SUPPORT)), yes)
#    ifneq ($(MTK_CAM_HAL_VERSION),)
#        ifeq ($(strip $(MTK_CAM_HAL_VERSION)), 1)
#            DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_callbackclient.xml
#            PRODUCT_PACKAGES += vendor.mediatek.hardware.camera.callbackclient@1.0-impl
#            PRODUCT_PACKAGES += vendor.mediatek.hardware.camera.callbackclient@1.1-impl
#            PRODUCT_PROPERTY_OVERRIDES += vendor.camera.mmsdk.enable=1
#        endif
#    endif
#endif
## Platform libs
#PRODUCT_PACKAGES += libmtkcutils
#PRODUCT_PACKAGES += libmtkutils
#PRODUCT_PACKAGES += libmtkproperty
#PRODUCT_PACKAGES += libmtkrillog
#PRODUCT_PACKAGES += libmtkhardware_legacy
#PRODUCT_PACKAGES += libmtksysutils
#PRODUCT_PACKAGES += libmtknetutils
#
#PRODUCT_PACKAGES += muxreport
#PRODUCT_PACKAGES += mtkrild
#PRODUCT_PACKAGES += mtk-ril
#PRODUCT_PACKAGES += libmtkutilril
#PRODUCT_PACKAGES += gsm0710muxd

#ifeq ($(strip $(MTK_RIL_MODE)), c6m_1rild)
#    PRODUCT_PACKAGES += libmtk-ril
#    PRODUCT_PACKAGES += mtkfusionrild
#    PRODUCT_PACKAGES += librilfusion
#    ifeq ($(strip $(RAT_CONFIG_C2K_SUPPORT)),yes)
#        PRODUCT_PACKAGES += libvia-ril
#    endif
#    PRODUCT_PACKAGES += libcarrierconfig
#endif

PRODUCT_PACKAGES += md_minilog_util
ifeq ($(strip $(MTK_GMO_ROM_OPTIMIZE)), yes)
    ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
        ifeq ($(strip $(TARGET_BUILD_VARIANT)),eng)
            PRODUCT_PACKAGES += SimRecoveryTestTool
        endif
    endif
else
    ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
        ifneq ($(strip $(TARGET_BUILD_VARIANT)),user)
            PRODUCT_PACKAGES += SimRecoveryTestTool
        endif
    endif
endif
#PRODUCT_PACKAGES += libratconfig
# External SIM support
ifeq ($(strip $(MSSI_MTK_EXTERNAL_SIM_SUPPORT)), yes)
    ifneq ($(wildcard vendor/mediatek/proprietary/external/vsimadaptorclient/Android.bp),)
        PRODUCT_PACKAGES += libvsim-adaptor-client
    endif
    # RSIM test APK/OSI
    $(call inherit-product-if-exists, vendor/mediatek/proprietary/packages/apps/SilverHelper/device.mk)
endif

## Remote SIM unlock
#ifeq ($(strip $(SIM_ME_LOCK_MODE)), 1)
#    PRODUCT_PACKAGES += libsimmelock
#endif
#RJIO RSU components
PRODUCT_PACKAGES += lib_remote_simlock
PRODUCT_PACKAGES += SubsidyLock
#PRODUCT_PACKAGES += libslcjni

#ifeq ($(strip $(RAT_CONFIG_C2K_SUPPORT)),yes)
##For C2K RIL
#PRODUCT_PACKAGES += \
#          viarild \
#          libc2kril \
#          libviatelecom-withuim-ril \
#          viaradiooptions \
#          librpcril \
#          ctclient

##Set CT6M_SUPPORT
#ifeq ($(strip $(CT6M_SUPPORT)), yes)
#PRODUCT_PACKAGES += CdmaSystemInfo
#PRODUCT_PROPERTY_OVERRIDES += ro.ct6m_support=1
#endif

##For PPPD
#PRODUCT_PACKAGES += \
#          ip-up-cdma \
#          ipv6-up-cdma \
#          link-down-cdma \
#          pppd_via
#
##For C2K control modules
#PRODUCT_PACKAGES += \
#          libc2kutils \
#          flashlessd \
#          statusd
#endif

# MAL shared library
PRODUCT_PACKAGES += libmdfx
PRODUCT_PACKAGES += libmal_mdmngr
PRODUCT_PACKAGES += libmal_nwmngr
PRODUCT_PACKAGES += libmal_rilproxy
PRODUCT_PACKAGES += libmal_simmngr
PRODUCT_PACKAGES += libmal_datamngr
PRODUCT_PACKAGES += libmal_rds
PRODUCT_PACKAGES += libmal_epdga
PRODUCT_PACKAGES += libmal_imsmngr
PRODUCT_PACKAGES += libmal

PRODUCT_PACKAGES += volte_imsm
PRODUCT_PACKAGES += volte_imspa

# MAL-Dongle shared library
PRODUCT_PACKAGES += libmd_mdmngr
PRODUCT_PACKAGES += libmd_rilproxy
PRODUCT_PACKAGES += libmd_simmngr
PRODUCT_PACKAGES += libmd_datamngr
PRODUCT_PACKAGES += libmd_nwmngr
PRODUCT_PACKAGES += libmd

# # Volte IMS shared library
PRODUCT_PACKAGES += volte_imspa_md

# Add for (VzW) chipset test
ifneq ($(strip $(MTK_VZW_CHIPTEST_MODE_SUPPORT)), 0)
PRODUCT_PACKAGES += libatch
PRODUCT_PACKAGES += libatcputil
PRODUCT_PACKAGES += atcp
PRODUCT_PACKAGES += libswext_plugin
PRODUCT_PACKAGES += libnetmngr_plugin

PRODUCT_PACKAGES += liblannetmngr_core
PRODUCT_PACKAGES += liblannetmngr_api
PRODUCT_PACKAGES += lannetmngrd
PRODUCT_PACKAGES += lannetmngr_test
endif


# WAPI
ifneq ($(strip $(BUILD_GMS)), yes)
    PRODUCT_PACKAGES += WapiCertManager
    PRODUCT_PACKAGES += libwapi_cert_jni
endif

# include init.volte.rc
# ifeq ($(MTK_IMS_SUPPORT),yes)
#     ifneq ($(wildcard $(MTK_TARGET_PROJECT_FOLDER)/init.volte.rc),)
#         PRODUCT_COPY_FILES += $(MTK_TARGET_PROJECT_FOLDER)/init.volte.rc:root/init.volte.rc
#     else
#         ifneq ($(wildcard $(MTK_PROJECT_FOLDER)/init.volte.rc),)
#             PRODUCT_COPY_FILES += $(MTK_PROJECT_FOLDER)/init.volte.rc:root/init.volte.rc
#         else
#             PRODUCT_COPY_FILES += $(LOCAL_PATH)/init.volte.rc:root/init.volte.rc
#         endif
#     endif
# endif

##include multi_init.rc in meta mode and factory mode.
#PRODUCT_COPY_FILES += $(LOCAL_PATH)/multi_init.rc:$(MTK_TARGET_VENDOR_RC)/multi_init.rc

## WFCA Process
#ifneq ($(strip $(MTK_BUILD_IGNORE_IMS_REPO)),yes)
#    ifeq ($(strip $(MTK_WFC_SUPPORT)),yes)
#      PRODUCT_PACKAGES += wfca
#    endif
#endif


# Hwui program binary service
PRODUCT_PACKAGES += program_binary_service
PRODUCT_PACKAGES += program_binary_builder
# Hwui extension
PRODUCT_PACKAGES += libhwuiext

# PPL only enalbed in internal + NON GMS + Non Low memory
ifneq ($(wildcard vendor/mediatek/internal/mtkcta_enable),)
ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
ifeq ($(strip $(MSSI_MTK_PRIVACY_PROTECTION_LOCK)),yes)
    ifneq ($(strip $(BUILD_GMS)), yes)
        ifneq ($(strip $(MTK_GMO_ROM_OPTIMIZE)), yes)
            PRODUCT_PACKAGES += PrivacyProtectionLock
#           PRODUCT_PACKAGES += ppl_agent
#           DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_pplagent.xml
#           PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_privacy_protection_lock=1
        endif
    endif
endif
endif
endif

#ifeq ($(strip $(GOOGLE_RELEASE_RIL)), yes)
#    PRODUCT_PACKAGES += libril
#else
#    PRODUCT_PACKAGES += librilmtk
#endif

ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
    PRODUCT_PACKAGES += mediatek-packages-teleservice
    PRODUCT_COPY_FILES += $(call add-to-product-copy-files-if-exists,vendor/mediatek/proprietary/frameworks/opt/teleservice/mediatek-packages-teleservice.xml:system/etc/permissions/mediatek-packages-teleservice.xml:mtk)
endif

ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
ifneq ($(wildcard vendor/mediatek/proprietary/packages/services/Telecomm/Android.bp),)
  ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
    PRODUCT_PACKAGES += MtkTelecom
    ifneq ($(strip $(BUILD_GMS)), yes)
      PRODUCT_PACKAGES += CallRecorderService
    endif
    PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.log.tag.Telecom=I
  endif
endif
endif
endif
# Telephony end

# For MTK MediaProvider
# PRODUCT_PACKAGES += MtkMediaProvider

# For MTK Camera
PRODUCT_PACKAGES += Camera0
PRODUCT_PACKAGES += Camera
# For PostAlgo Service
PRODUCT_PACKAGES += camerapostalgo
PRODUCT_PACKAGES += libcampostalgo
PRODUCT_PACKAGES += libcampostalgo_interface

PRODUCT_PACKAGES += libpostalgo_3rdparty.core
PRODUCT_PACKAGES += libpostalgo_3rdparty.mtk
PRODUCT_PACKAGES += libpostalgo_3rdparty.customer
PRODUCT_PACKAGES += libpostalgo_3rdparty
PRODUCT_PACKAGES += libpostalgo_3rdparty.plugin.features
PRODUCT_PACKAGES += libpostalgo.plugin.s_filter
PRODUCT_PACKAGES += libcampostalgo_featurepipe
PRODUCT_PACKAGES += libpostalgo_stdutils
PRODUCT_PACKAGES += libpostalgo_imgbuf
PRODUCT_PACKAGES += libpostalgo_grallocutils
PRODUCT_PACKAGES += libgralloc_extra_sys
PRODUCT_PACKAGES += libpostalgo_metadata
PRODUCT_PACKAGES += libpostalgo.plugin.filter
PRODUCT_PACKAGES += libpostalgo.plugin.portrait
PRODUCT_PACKAGES += libpostalgo.plugin.fb
PRODUCT_PACKAGES += libpostalgo.plugin.hdr
PRODUCT_PACKAGES += libpostalgo.plugin.fb
PRODUCT_PACKAGES += libpostalgo.plugin.vfb

#PRODUCT_PACKAGES += Panorama
#PRODUCT_PACKAGES += NativePip
#PRODUCT_PACKAGES += SlowMotion
#PRODUCT_PACKAGES += CameraRoot
# for Advanced Camera Service
PRODUCT_PACKAGES += mtk_advcamserver

# MediaTek Camera Hal
#PRODUCT_PACKAGES += mtkcam-debug

# for HIDLLomoHal
#PRODUCT_PACKAGES += vendor.mediatek.hardware.camera.lomoeffect@1.0-impl

# for HIDLCCAPHal
#PRODUCT_PACKAGES += vendor.mediatek.hardware.camera.ccap@1.0-impl

#PRODUCT_DEFAULT_PROPERTY_OVERRIDES += camera.disable_zsl_mode=1
#PRODUCT_PROPERTY_OVERRIDES += vendor.camera.mdp.dre.enable=0
#PRODUCT_PROPERTY_OVERRIDES += vendor.camera.mdp.cz.enable=0
#
## camera hal3 default buffer count for imgo.
## (overridable in platform-/project-level device.mk)
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.min.high_ram.imgo=8
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.min.low_ram.imgo=6
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.base.imgo=5
#
## camera hal3 default buffer count for rrzo.
## (overridable in platform-/project-level device.mk)
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.min.high_ram.rrzo=8
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.min.low_ram.rrzo=6
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.base.rrzo=5
#
## camera hal3 default buffer count for lcso.
## (overridable in platform-/project-level device.mk)
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.min.high_ram.lcso=8
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.min.low_ram.lcso=6
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.base.lcso=5
#
## camera hal3 default buffer count for rsso.
## (overridable in platform-/project-level device.mk)
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.min.high_ram.rsso=8
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.min.low_ram.rsso=6
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.base.rsso=5
#
## camera hal3 default buffer count for fd yuv.
## (overridable in platform-/project-level device.mk)
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.min.high_ram.fdyuv=8
#PRODUCT_PROPERTY_OVERRIDES += persist.vendor.camera3.pipeline.bufnum.min.low_ram.fdyuv=6

#PRODUCT_PACKAGES += MtkCodecService
#PRODUCT_PACKAGES += autokd
#RODUCT_PACKAGES += \
#    dhcp6c \
#    dhcp6ctl \
#    dhcp6c.conf \
#    dhcp6cDNS.conf \
#    dhcp6s \
#    dhcp6s.conf \
#    dhcp6c.script \
#    dhcp6cctlkey \
#    libifaddrs

# meta tool
include $(wildcard vendor/mediatek/proprietary/buildinfo_sys/label.ini)
$(call inherit-product-if-exists, vendor/mediatek/proprietary/buildinfo_sys/branch.mk)
#PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.mediatek.version.release=$(strip $(MTK_INTERNAL_BUILD_VERNO))
#PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mediatek.version.release=$(strip $(MTK_INTERNAL_BUILD_VERNO))

# To specify customer's releasekey
ifdef SYS_TARGET_PROJECT
ifndef MTK_TARGET_PROJECT
ifneq ($(wildcard $(strip $(SYS_TARGET_PROJECT_FOLDER))/security),)
  PRODUCT_DEFAULT_DEV_CERTIFICATE := $(strip $(SYS_TARGET_PROJECT_FOLDER))/security/releasekey
else ifneq ($(wildcard device/mediatek/security),)
  PRODUCT_DEFAULT_DEV_CERTIFICATE := device/mediatek/security/releasekey
else
  ifeq ($(MSSI_MTK_SIGNATURE_CUSTOMIZATION),yes)
    ifeq ($(wildcard device/mediatek/security/$(strip $(SYS_TARGET_PROJECT))),)
      $(error Please create device/mediatek/security/$(strip $(SYS_TARGET_PROJECT))/ and put your releasekey there!!)
    else
      PRODUCT_DEFAULT_DEV_CERTIFICATE := device/mediatek/security/$(strip $(SYS_TARGET_PROJECT))/releasekey
    endif
  else
#   Not specify PRODUCT_DEFAULT_DEV_CERTIFICATE and the default testkey will be used.
  endif
endif
endif
endif

## Bluetooth Low Energy Capability
#PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.bluetooth_le.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.bluetooth_le.xml

## Bluetooth DUN profile
#ifeq ($(MTK_BT_BLUEDROID_DUN_GW_12),yes)
#PRODUCT_PROPERTY_OVERRIDES += bt.profiles.dun.enabled=1
#PRODUCT_PACKAGES += pppd_btdun libpppbtdun.so
#endif

## Bluetooth BIP profile cover art feature
#ifeq ($(MTK_BT_BLUEDROID_AVRCP_TG_16),yes)
#  PRODUCT_PROPERTY_OVERRIDES += bt.profiles.bip.coverart.enable=1
#endif

## Bluetooth AVRCP Support Multi Player feature
#ifeq ($(MTK_BT_AVRCP_TG_MULTI_PLAYER_SUPPORT), yes)
#  PRODUCT_PROPERTY_OVERRIDES += bt.profiles.avrcp.multiPlayer.enable=1
#else
#  PRODUCT_PROPERTY_OVERRIDES += bt.profiles.avrcp.multiPlayer.enable=0
#endif

# Customer configurations
PRODUCT_COPY_FILES += $(call add-to-product-copy-files-if-exists,$(MTK_TARGET_PROJECT_FOLDER)/custom.conf:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/custom.conf)
PRODUCT_COPY_FILES += $(LOCAL_PATH)/custom.conf:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/custom.conf

#kte modified by <dengli>@<20220311> for <add vendor/partner_gms/ >
## GMS interface
ifdef BUILD_GMS
ifeq ($(strip $(BUILD_GMS)), yes)
$(call inherit-product-if-exists, vendor/partner_gms/products/gms.mk)
endif
endif

# prebuilt interface
$(call inherit-product-if-exists, vendor/mediatek/common/device-vendor.mk)

# mtklog config
ifeq ($(strip $(MTK_BASIC_PACKAGE)), yes)
  ifeq ($(TARGET_BUILD_VARIANT),eng)
    PRODUCT_COPY_FILES += $(LOCAL_PATH)/mtklog/mtklog-config-basic-eng.prop:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/mtklog-config.prop:mtk
  else
    PRODUCT_COPY_FILES += $(LOCAL_PATH)/mtklog/mtklog-config-basic-user.prop:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/mtklog-config.prop:mtk
  endif
else
  ifeq ($(TARGET_BUILD_VARIANT),eng)
    PRODUCT_COPY_FILES += $(LOCAL_PATH)/mtklog/mtklog-config-bsp-eng.prop:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/mtklog-config.prop:mtk
  else
    PRODUCT_COPY_FILES += $(LOCAL_PATH)/mtklog/mtklog-config-bsp-user.prop:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/mtklog-config.prop:mtk
  endif
endif

## ECC List Customization
#$(call inherit-product-if-exists, vendor/mediatek/proprietary/external/EccList/EccList.mk)

# fonts
$(call inherit-product-if-exists, frameworks/base/data/fonts/fonts.mk)
$(call inherit-product-if-exists, external/naver-fonts/fonts.mk)
$(call inherit-product-if-exists, external/noto-fonts/fonts.mk)
$(call inherit-product-if-exists, external/roboto-fonts/fonts.mk)
$(call inherit-product-if-exists, frameworks/base/data/fonts/openfont/fonts.mk)

# 3Dwidget
$(call inherit-product-if-exists, vendor/mediatek/proprietary/frameworks/base/3dwidget/appwidget.mk)

# AAPT Config
$(call inherit-product-if-exists, $(LOCAL_PATH)/aapt/aapt_config.mk)

#
# MediaTek Operator features configuration
#
ifdef OPTR_SPEC_SEG_DEF
  ifneq ($(strip $(OPTR_SPEC_SEG_DEF)),NONE)
    include device/mediatek/system/common/OpBase.mk

    # To compatible with RSC deactivated project
    ifneq ($(strip $(OPTR_SPEC_SEG_DEF)),KIT)
      OPTR := $(word 1,$(subst _,$(space),$(OPTR_SPEC_SEG_DEF)))
      SPEC := $(word 2,$(subst _,$(space),$(OPTR_SPEC_SEG_DEF)))
      SEG  := $(word 3,$(subst _,$(space),$(OPTR_SPEC_SEG_DEF)))

      $(call inherit-product-if-exists, vendor/mediatek/proprietary/operator/SPEC/$(OPTR)/$(SPEC)/$(SEG)/optr_package_config.mk)

    #  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.operator.optr=$(OPTR)
    #  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.operator.spec=$(SPEC)
    #  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.operator.seg=$(SEG)
    #  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.operator.optr=$(OPTR)
    #  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.operator.spec=$(SPEC)
    #  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.operator.seg=$(SEG)
    endif
  endif
endif

PRODUCT_PACKAGES += DataTransfer

## MediatekDM package & lib
#ifeq ($(strip $(MTK_MDM_APP)),yes)
#    PRODUCT_PACKAGES += MediatekDM
#endif

# CTM
ifeq ($(strip $(MSSI_MTK_CTM_SUPPORT)),yes)
PRODUCT_PACKAGES += ctm
endif

## SmsReg package
#ifeq ($(strip $(MTK_SMSREG_APP)),yes)
#    PRODUCT_PACKAGES += SmsReg
#endif

#$(call inherit-product-if-exists, vendor/mediatek/proprietary/frameworks/base/voicecommand/cfg/voicecommand.mk)

#added dependency in relation to libvoicerecognition_jni
ifneq ($(wildcard vendor/mediatek/proprietary/external/voiceunlock2),)
  ifeq ($(strip $(MSSI_MTK_VOW_SUPPORT)),yes)
    PRODUCT_PACKAGES += libvoicerecognition_jni
    PRODUCT_PACKAGES += libvoicerecognition

    PRODUCT_PACKAGES += libvow_ap_train_hhhh
    PRODUCT_PACKAGES += libvow_ap_train_hhha
    PRODUCT_PACKAGES += libvow_ap_train_hhaa
    PRODUCT_PACKAGES += libvow_ap_train_dddd
    PRODUCT_PACKAGES += libvow_ap_train_nnnn

    PRODUCT_PACKAGES += VoiceCommand
    ifeq ($(strip $(MSSI_MTK_VOW_AMAZON_SUPPORT)),yes)
      PRODUCT_PACKAGES += HandsFreeAssistant
    endif
    PRODUCT_PACKAGES += VoiceUnlock
    PRODUCT_PACKAGES += MtkVoiceWakeupInteraction
  endif
endif

ifeq ($(strip $(MSSI_MTK_VOW_SUPPORT)),yes)
  ifeq ($(strip $(MSSI_MTK_VOW_GVA_SUPPORT)),yes)
    ifeq ($(strip $(BUILD_GMS)), yes)
      PRODUCT_PACKAGES += HotwordEnrollmentOKGoogleCOMMON
      PRODUCT_PACKAGES += HotwordEnrollmentXGoogleCOMMON
      PRODUCT_PACKAGES += com.android.hotwordenrollment.common.util
    endif
  endif
endif

ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)),0)
ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)),yes)
    PRODUCT_PACKAGES += via-plugin
endif
endif

#ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), ss)
#  PRODUCT_PROPERTY_OVERRIDES += persist.radio.multisim.config=ss
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.radio.msimmode=ss
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.radio.max.multisim=ss
#endif
#ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), dsds)
#  PRODUCT_PROPERTY_OVERRIDES += persist.radio.multisim.config=dsds
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.radio.msimmode=dsds
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.radio.max.multisim=dsds
#endif
#ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), dsda)
#  PRODUCT_PROPERTY_OVERRIDES += persist.radio.multisim.config=dsda
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.radio.msimmode=dsda
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.radio.max.multisim=dsda
#endif
#ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), tsts)
#  PRODUCT_PROPERTY_OVERRIDES += persist.radio.multisim.config=tsts
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.radio.msimmode=tsts
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.radio.max.multisim=tsts
#endif
#ifeq ($(strip $(MTK_MULTI_SIM_SUPPORT)), qsqs)
#  PRODUCT_PROPERTY_OVERRIDES += persist.radio.multisim.config=qsqs
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.radio.msimmode=qsqs
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.radio.max.multisim=qsqs
#endif


#ifeq ($(strip $(MTK_MEMORY_COMPRESSION_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_mem_comp_support=1
#endif
#
#ifeq ($(strip $(MTK_WAPI_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_wapi_support=1
#endif
#
#ifeq ($(strip $(MTK_AGPS_APP)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_agps_app=1
#endif
#
#ifeq ($(strip $(MTK_FM_TX_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_fm_tx_support=1
#endif
#
#ifeq ($(strip $(MTK_VOICE_UI_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_voice_ui_support=1
#endif
#
#ifeq ($(strip $(MTK_DM_APP)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_dm_app=1
#endif
#
#ifeq ($(strip $(MTK_MATV_ANALOG_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_matv_analog_support=1
#endif

PRODUCT_PACKAGES += wificond
PRODUCT_PACKAGES += hs20-osu-client

#DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_wifi.xml

#ifeq ($(strip $(MTK_GPS_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_gps_support=1
#else
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_gps_support=0
#endif

ifeq ($(strip $(MSSI_MTK_OMACP_SUPPORT)), yes)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.mtk_omacp_support=1
endif

#ifeq ($(strip $(HAVE_MATV_FEATURE)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.have_matv_feature=1
#endif
#
#ifeq ($(strip $(MTK_BT_FM_OVER_BT_VIA_CONTROLLER)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_bt_fm_over_bt=1
#endif
#
#ifeq ($(strip $(MTK_DHCPV6C_WIFI)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_dhcpv6c_wifi=1
#endif
#
#ifeq ($(strip $(MTK_FM_SHORT_ANTENNA_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_fm_short_antenna_support=1
#endif
#
#ifeq ($(strip $(HAVE_AACENCODE_FEATURE)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.have_aacencode_feature=1
#endif
#
#ifeq ($(strip $(MTK_CTA_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_cta_support=1
#endif

#ifeq ($(strip $(MTK_CLEARMOTION_SUPPORT)),yes)
#  PRODUCT_PACKAGES += libMJCjni
#  PRODUCT_PROPERTY_OVERRIDES += \
#    persist.sys.display.clearMotion=0
#  PRODUCT_PROPERTY_OVERRIDES += \
#    persist.clearMotion.fblevel.nrm=255
#  PRODUCT_PROPERTY_OVERRIDES += \
#    persist.clearMotion.fblevel.bdr=255
#endif

#ifeq ($(strip $(MTK_PHONE_VT_VOICE_ANSWER)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_phone_vt_voice_answer=1
#endif
#
#ifeq ($(strip $(MTK_PHONE_VOICE_RECORDING)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_phone_voice_recording=1
#endif
#
#ifeq ($(strip $(MTK_POWER_SAVING_SWITCH_UI_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_pwr_save_switch=1
#endif
#
#ifeq ($(strip $(MTK_FD_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_fd_support=1
#endif
#
##DRM part
##OMA DRM
#ifeq ($(strip $(MTK_OMADRM_SUPPORT)), yes)
#    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_oma_drm_support=1
#endif

#AOSP OMA DRM implementation
PRODUCT_PACKAGES += libfwdlockengine
#PRODUCT_PROPERTY_OVERRIDES += drm.service.enabled=true
PRODUCT_PACKAGES += libdcfdecoderjni
PRODUCT_PACKAGES += libdrmmtkutil

ifeq ($(strip $(MSSI_MTK_FLV_PLAYBACK_SUPPORT)), yes)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.mtk_flv_playback_support=1
endif

##Playready DRM
#ifeq ($(strip $(MTK_PLAYREADY_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_playready_drm_support=1
#endif
#
#########
#ifeq ($(strip $(MTK_DISABLE_CAPABILITY_SWITCH)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_disable_cap_switch=1
#endif
#
#ifeq ($(strip $(MTK_LOG2SERVER_APP)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_log2server_app=1
#endif
#
#ifeq ($(strip $(MTK_FM_RECORDING_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_fm_recording_support=1
#endif
#
#ifeq ($(strip $(MTK_FD_FORCE_REL_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_fd_force_rel_support=1
#endif
#
#ifeq ($(strip $(MTK_BRAZIL_CUSTOMIZATION_CLARO)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.brazil_cust_claro=1
#endif
#
#ifeq ($(strip $(MTK_BRAZIL_CUSTOMIZATION_VIVO)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.brazil_cust_vivo=1
#endif
#
#ifeq ($(strip $(MTK_MTKPS_PLAYBACK_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_mtkps_playback_support=1
#endif
#
#
#ifeq ($(strip $(MTK_RAT_WCDMA_PREFERRED)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_rat_wcdma_preferred=1
#endif
#
#ifeq ($(strip $(MTK_SMSREG_APP)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_smsreg_app=1
#endif
#
#ifeq ($(strip $(MTK_TB_APP_CALL_FORCE_SPEAKER_ON)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_tb_call_speaker_on=1
#endif
#
#ifeq ($(strip $(MTK_EMMC_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_emmc_support=1
#endif
#
#ifeq ($(strip $(MTK_UFS_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_ufs_support=1
#endif
#
#ifeq ($(strip $(MTK_FM_50KHZ_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_fm_50khz_support=1
#endif
#
#ifeq ($(strip $(MTK_DEFAULT_WRITE_DISK)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_default_write_disk=1
#endif
#
#ifeq ($(strip $(MTK_TETHERINGIPV6_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_tetheringipv6_support=1
#endif
#
#ifeq ($(strip $(MTK_PHONE_NUMBER_GEODESCRIPTION)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_phone_number_geo=1
#endif
#
#ifeq ($(strip $(RAT_CONFIG_C2K_SUPPORT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_c2k_support=1
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.radio.flashless.fsm=0
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.radio.flashless.fsm_cst=0
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.radio.flashless.fsm_rw=0
#
#  # network property
#   ifeq ($(strip $(RAT_CONFIG_LTE_SUPPORT)),yes)
#      PRODUCT_PROPERTY_OVERRIDES += telephony.lteOnCdmaDevice=1
#   endif
#endif
#
#ifeq ($(strip $(EVDO_DT_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.evdo_dt_support=1
#endif

#ifeq ($(strip $(EVDO_DT_VIA_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.evdo_dt_via_support=1
#endif

#PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_ril_mode=$(strip $(MTK_RIL_MODE))
#ifneq ($(strip $(MTK_RIL_MODE)), c6m_1rild)
#    PRODUCT_PACKAGES += rilproxy
#    PRODUCT_PACKAGES += mtk-rilproxy
#    PRODUCT_PACKAGES += lib-rilproxy
#endif

#PRODUCT_PROPERTY_OVERRIDES += ro.vendor.md_prop_ver=1
#
#ifeq ($(strip $(MTK_RAT_BALANCING)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_rat_balancing=1
#endif
#
#ifeq ($(strip $(WIFI_WEP_KEY_ID_SET)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.wifi_wep_key_id_set=1
#endif
#
#ifeq ($(strip $(MTK_ENABLE_MD1)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_enable_md1=1
#endif
#
#ifeq ($(strip $(MTK_ENABLE_MD2)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_enable_md2=1
#endif
#
#ifeq ($(strip $(MTK_ENABLE_MD3)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_enable_md3=1
#endif
#
##For SOTER
#ifeq ($(strip $(MTK_SOTER_SUPPORT)), yes)
#    PRODUCT_PROPERTY_OVERRIDES += ro.mtk_soter_support=1
#endif
#
#ifeq ($(strip $(MTK_NFC_ADDON_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_nfc_addon_support=1
#endif
#
#ifeq ($(strip $(MTK_BENCHMARK_BOOST_TP)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_benchmark_boost_tp=1
#endif
#
#ifeq ($(strip $(MTK_FLIGHT_MODE_POWER_OFF_MD)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_flight_mode_power_off_md=1
#endif

ifeq ($(strip $(MTK_BT_BLE_MANAGER_SUPPORT)), yes)
  PRODUCT_PACKAGES += BluetoothLe \
                      BLEManager
endif

#For GattProfile
PRODUCT_PACKAGES += GattProfile

#For BtAutoTest
PRODUCT_PACKAGES += BtAutoTest

#ifeq ($(strip $(MTK_AAL_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_aal_support=1
#endif
#
#ifeq ($(strip $(MTK_ULTRA_DIMMING_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_ultra_dimming_support=1
#endif
#
#ifeq ($(strip $(MTK_DRE30_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_dre30_support=1
#endif
#
#ifneq ($(strip $(MTK_PQ_SUPPORT)), no)
#    ifeq ($(strip $(MTK_PQ_SUPPORT)), PQ_OFF)
#        PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_pq_support=0
#    else
#        ifeq ($(strip $(MTK_PQ_SUPPORT)), PQ_HW_VER_2)
#            PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_pq_support=2
#        else
#            ifeq ($(strip $(MTK_PQ_SUPPORT)), PQ_HW_VER_3)
#                PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_pq_support=3
#            else
#                PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_pq_support=0
#            endif
#        endif
#    endif
#endif
#
## pq color mode, default mode is 1 (DISP)
#ifeq ($(strip $(MTK_PQ_COLOR_MODE)), OFF)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_pq_color_mode=0
#else
#  ifeq ($(strip $(MTK_PQ_COLOR_MODE)), MDP)
#    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_pq_color_mode=2
#  else
#    ifeq ($(strip $(MTK_PQ_COLOR_MODE)), DISP_MDP)
#        PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_pq_color_mode=3
#    else
#        PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_pq_color_mode=1
#    endif
#  endif
#endif
#
#ifeq ($(strip $(MSSI_MTK_MIRAVISION_SETTING_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_miravision_support=1
#endif

ifeq ($(strip $(MSSI_MTK_MIRAVISION_SETTING_SUPPORT)), yes)
    PRODUCT_PACKAGES += MiraVision
    PRODUCT_PACKAGES += libMiraVision_jni
endif

#ifeq ($(strip $(MTK_MIRAVISION_IMAGE_DC_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_miravision_image_dc=1
#endif
#
#ifeq ($(strip $(MTK_BLULIGHT_DEFENDER_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_blulight_def_support=1
#endif
#
#ifeq ($(strip $(MTK_CHAMELEON_DISPLAY_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_chameleon_support=1
#endif
#
#ifeq ($(strip $(MTK_TETHERING_EEM_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_tethering_eem_support=1
#endif
#
#ifeq ($(strip $(MTK_WFD_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_wfd_support=1
#endif
#
#ifeq ($(strip $(MTK_WFD_SINK_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_wfd_sink_support=1
#endif
#
#ifeq ($(strip $(MTK_WFD_SINK_UIBC_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_wfd_sink_uibc_support=1
#endif
#
#ifeq ($(strip $(MTK_CROSSMOUNT_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_crossmount_support=1
#endif
#
#ifeq ($(strip $(MTK_MULTIPLE_TDLS_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_multiple_tdls_support=1
#endif

ifeq ($(strip $(MSSI_MTK_SYSTEM_UPDATE_SUPPORT)), yes)
  ifneq ($(strip $(TARGET_BUILD_VARIANT)),user)
    PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.mtk_system_update_support=1
  endif
endif

#ifeq ($(strip $(MTK_IPV6_TETHER_PD_MODE)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_ipv6_tether_pd_mode=1
#endif
#
#ifeq ($(strip $(MTK_GMO_ROM_OPTIMIZE)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.gmo.rom_optimize=1
#  ifeq ($(TARGET_BUILD_VARIANT), eng)
#    PRODUCT_PROPERTY_OVERRIDES += ro.lmk.debug=true
#  endif
#endif
#
#ifeq ($(strip $(MTK_MDM_APP)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_mdm_app=1
#endif
#
#ifeq ($(strip $(MTK_MDM_LAWMO)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_mdm_lawmo=1
#endif
#
#ifeq ($(strip $(MTK_MDM_FUMO)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_mdm_fumo=1
#endif
#
#ifeq ($(strip $(MTK_MDM_SCOMO)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_mdm_scomo=1
#endif
#
#ifeq ($(strip $(MTK_MULTISIM_RINGTONE_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_multisim_ringtone=1
#endif
#
#ifeq ($(strip $(MTK_MT8193_HDCP_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_mt8193_hdcp_support=1
#endif
#
#ifeq ($(strip $(PURE_AP_USE_EXTERNAL_MODEM)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.pure_ap_use_external_modem=1
#endif
#
#ifeq ($(strip $(MTK_WFD_HDCP_TX_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_wfd_hdcp_tx_support=1
#endif
#
#ifeq ($(strip $(MTK_WFD_HDCP_RX_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_wfd_hdcp_rx_support=1
#endif
#
#ifeq ($(strip $(MTK_WORLD_PHONE_POLICY)), 1)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_world_phone_policy=1
#else
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_world_phone_policy=0
#endif
#
#ifeq ($(strip $(MTK_ECCCI_C2K)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_md_world_mode_support=1
#endif
#
#ifeq ($(strip $(MTK_AUDIO_CHANGE_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_audio_change_support=1
#endif
#
#ifeq ($(strip $(MTK_SIM_HOT_SWAP_COMMON_SLOT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_sim_hot_swap_common_slot=1
#endif
#
ifeq ($(strip $(MSSI_MTK_CTA_SET)), yes)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.mtk_cta_set=1
  PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/ntp
endif
# Add for PMS support removable system app
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.pms_removable=1
#
#ifeq ($(strip $(EVDO_IR_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.evdo_ir_support=1
#endif
#
#ifeq ($(strip $(MTK_MULTI_PARTITION_MOUNT_ONLY_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_multi_patition=1
#endif
#
#ifeq ($(strip $(MTK_WIFI_CALLING_RIL_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_wifi_calling_ril_support=1
#endif
#
#ifeq ($(strip $(MTK_DRM_KEY_MNG_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_key_manager_support=1
#endif
#
#ifeq ($(strip $(MTK_RUNTIME_PERMISSION_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_runtime_permission=1
#endif
#
## enable zsd+hdr
#ifeq ($(strip $(MTK_CAM_ZSDHDR_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_zsdhdr_support=1
#endif
#
#ifeq ($(strip $(MTK_CAM_DUAL_ZOOM_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_cam_dualzoom_support=1
#endif
#
#ifeq ($(strip $(MTK_CAM_STEREO_DENOISE_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_cam_dualdenoise_support=1
#endif
#
#ifeq ($(strip $(MTK_CLEARMOTION_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_clearmotion_support=1
#endif
#
#ifeq ($(strip $(MTK_DISPLAY_120HZ_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_display_120hz_support=1
#endif

#ifeq ($(strip $(MTK_SLOW_MOTION_VIDEO_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_slow_motion_support=1
#  PRODUCT_PACKAGES += libMtkVideoSpeedEffect
#  PRODUCT_PACKAGES += libjni_slow_motion
#endif

#ifeq ($(strip $(MTK_CAM_STEREO_CAMERA_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_cam_stereo_camera_support=1
#endif
#
#ifeq ($(strip $(MTK_LTE_DC_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_lte_dc_support=1
#endif
#
#ifeq ($(strip $(MTK_ENABLE_MD5)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_enable_md5=1
#endif
#
#ifeq ($(strip $(MTK_FEMTO_CELL_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_femto_cell_support=1
#endif
#
#ifeq ($(strip $(MTK_SAFEMEDIA_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_safemedia_support=1
#endif
#
#ifeq ($(strip $(MTK_UMTS_TDD128_MODE)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_umts_tdd128_mode=1
#endif
#
#ifeq ($(strip $(MTK_SINGLE_IMEI)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_single_imei=1
#endif
#
#ifeq ($(strip $(MTK_SINGLE_3DSHOT_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_cam_single_3Dshot_support=1
#endif
#
#ifeq ($(strip $(MTK_CAM_MAV_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_cam_mav_support=1
#endif
#
#ifeq ($(strip $(MTK_CAM_FACEBEAUTY_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_cam_cfb=1
#endif
#
#ifeq ($(strip $(MTK_CAM_VIDEO_FACEBEAUTY_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_cam_vfb=1
#endif
#
#ifeq ($(strip $(MTK_RILD_READ_IMSI)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_rild_read_imsi=1
#endif
#
#ifeq ($(strip $(SIM_REFRESH_RESET_BY_MODEM)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.sim_refresh_reset_by_modem=1
#endif
#
#ifeq ($(strip $(MTK_EXTERNAL_SIM_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_external_sim_support=1
#endif
#
#ifeq ($(strip $(MTK_DISABLE_PERSIST_VSIM)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_persist_vsim_disabled=1
#endif
#
#ifneq ($(strip $(MTK_EXTERNAL_SIM_ONLY_SLOTS)),)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_external_sim_only_slots=$(strip $(MTK_EXTERNAL_SIM_ONLY_SLOTS))
#else
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_external_sim_only_slots=0
#endif
#
#ifeq ($(strip $(MTK_EXTERNAL_SIM_RSIM_ENHANCEMENT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_non_dsda_rsim_support=1
#endif

#ifeq ($(strip $(MTK_SUBTITLE_SUPPORT)), yes)
#  PRODUCT_PACKAGES += libvobsub_jni
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_subtitle_support=1
#endif

#ifeq ($(strip $(MTK_DFO_RESOLUTION_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_dfo_resolution_support=1
#endif
#
#ifeq ($(strip $(MTK_SMARTBOOK_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_smartbook_support=1
#endif

# HDCP
PRODUCT_PACKAGES += libstagefright_hdcp
PRODUCT_PACKAGES += libhdcp_helper

#ifeq ($(strip $(MTK_LIVE_PHOTO_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_live_photo_support=1
#endif
#
#ifeq ($(strip $(MTK_MOTION_TRACK_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_motion_track_support=1
#endif
#
#ifeq ($(strip $(MTK_PASSPOINT_R2_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_passpoint_r2_support=1
#endif
#
#ifeq ($(strip $(MTK_WIFIWPSP2P_NFC_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_wifiwpsp2p_nfc_support=1
#endif
#
#ifeq ($(strip $(MTK_TC1_FEATURE)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_tc1_feature=1
#endif
#
#ifneq ($(strip $(SIM_ME_LOCK_MODE)),)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.sim_me_lock_mode=$(strip $(SIM_ME_LOCK_MODE))
#else
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.sim_me_lock_mode=0
#endif
#
#ifneq ($(strip $(MTK_AP_INFO_COLLECT)),)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.ap_info_monitor=$(strip $(MTK_AP_INFO_COLLECT))
#else
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.ap_info_monitor=0
#endif

ifneq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)),)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += \
      ro.vendor.mtk_telephony_add_on_policy=$(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY))
else
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.mtk_telephony_add_on_policy=0
endif

#ifeq ($(strip $(MTK_EXTERNAL_MODEM_SLOT)), 1)
#endif
#ifeq ($(strip $(MTK_EXTERNAL_MODEM_SLOT)), 2)
#endif

#For 3rd party Baidu NLP provider
ifneq ($(wildcard vendor/mediatek/internal/baidunlp_enable),)
    ifneq ($(strip $(BUILD_GMS)), yes)
        PRODUCT_PACKAGES += Baidu_Location
        PRODUCT_PACKAGES += liblocSDK6c
        PRODUCT_PACKAGES += libnetworklocation
        PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/baidu_nlp
    endif
endif

## Data usage overview
#ifeq ($(strip $(MTK_DATAUSAGE_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_datausage_support=1
#endif

# VzW Device Type
ifeq ($(strip $(MSSI_MTK_VZW_DEVICE_TYPE)), 0)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.vzw_device_type=0
endif
ifeq ($(strip $(MSSI_MTK_VZW_DEVICE_TYPE)), 1)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.vzw_device_type=1
endif
ifeq ($(strip $(MSSI_MTK_VZW_DEVICE_TYPE)), 2)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.vzw_device_type=2
endif
ifeq ($(strip $(MSSI_MTK_VZW_DEVICE_TYPE)), 3)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.vzw_device_type=3
endif
ifeq ($(strip $(MSSI_MTK_VZW_DEVICE_TYPE)), 4)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.vzw_device_type=4
endif

# wifi offload service common library
ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
    PRODUCT_PACKAGES += wfo-common
    ifeq ($(strip $(MSSI_MTK_WFC_SUPPORT)), yes)
        PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.wfc.sys_wfc_support=1
        PRODUCT_PACKAGES += com.mediatek.ims.config.xml
        # PRODUCT_PACKAGES += WfoService
        #Define 93 MD and fusion ril
        ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
            #PRODUCT_PACKAGES += vendor.mediatek.hardware.wfo@1.0-service
            PRODUCT_PACKAGES += mediatek-wfo-legacy
            PRODUCT_PACKAGES += com.mediatek.wfo.legacy.xml
        endif
    endif
endif

##Define MD has the capability to setup IMS PDN
#ifeq ($(strip $(MTK_RIL_MODE)), c6m_1rild)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.md_auto_setup_ims=1
#endif

# IMS and VoLTE feature
ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
    ifneq ($(wildcard vendor/mediatek/proprietary/frameworks/opt/net/ims/Android.bp),)
        ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
            ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
                PRODUCT_PACKAGES += mediatek-ims-common
                PRODUCT_BOOT_JARS_EXTRA += mediatek-ims-common
            endif
        endif
    endif
    PRODUCT_PACKAGES += mediatek-ims-base
    PRODUCT_BOOT_JARS_EXTRA += mediatek-ims-base
endif
ifeq ($(strip $(MSSI_MTK_IMS_SUPPORT)), yes)
ifneq ($(wildcard vendor/mediatek/proprietary/operator/common),)
    ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
        PRODUCT_PACKAGES += ImsService
        PRODUCT_PACKAGES += mediatek-ims-oem-plugin
        PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/ims
        ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
            PRODUCT_PACKAGES += mediatek-ims-extension-plugin
            PRODUCT_PACKAGES += mediatek-ims-legacy
        endif
        #ifneq ($(strip $(MTK_RIL_MODE)), c6m_1rild)
        #    PRODUCT_PACKAGES += vendor.mediatek.hardware.imsa@1.0-service
        #endif
    endif
  #PRODUCT_PROPERTY_OVERRIDES += persist.vendor.ims_support=1
  #PRODUCT_PROPERTY_OVERRIDES += persist.vendor.mtk_dynamic_ims_switch=1
  ifneq ($(filter $(strip $(MTK_MULTIPLE_IMS_SUPPORT)),2 3 4),)
    #PRODUCT_PROPERTY_OVERRIDES += persist.vendor.mims_support=$(strip $(MTK_MULTIPLE_IMS_SUPPORT))
  else
    #PRODUCT_PROPERTY_OVERRIDES += persist.vendor.mims_support=1
  endif
endif
endif

##WFC feature
#ifeq ($(strip $(MTK_WFC_SUPPORT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.mtk_wfc_support=1
#  PRODUCT_PACKAGES += ipsec_mon
#endif

#ifeq ($(strip $(MTK_VOLTE_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.volte_support=1
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.mtk.volte.enable=1
#endif

build_mssi_vilte_package :=
ifeq ($(strip $(MSSI_MTK_VILTE_SUPPORT)),yes)
  #PRODUCT_PROPERTY_OVERRIDES += persist.vendor.vilte_support=1
  build_mssi_vilte_package := yes
else
  #PRODUCT_PROPERTY_OVERRIDES += persist.vendor.vilte_support=0
endif

ifeq ($(strip $(MSSI_MTK_VIWIFI_SUPPORT)),yes)
  #PRODUCT_PROPERTY_OVERRIDES += persist.vendor.viwifi_support=1
  build_mssi_vilte_package := yes
else
  #PRODUCT_PROPERTY_OVERRIDES += persist.vendor.viwifi_support=0
endif

ifdef build_mssi_vilte_package
  PRODUCT_PACKAGES += libmtk_vt_wrapper
  PRODUCT_PACKAGES += libmtk_vt_service
  #PRODUCT_PACKAGES += vendor.mediatek.hardware.videotelephony@1.0-impl
  PRODUCT_PACKAGES += vtservice
  #PRODUCT_PACKAGES += vtservice_hidl
  #DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_videotelephony.xml
endif

#ifeq ($(strip $(MTK_DIGITS_SUPPORT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.mtk_digits_support=1
#endif
#
## DTAG DUAL APN
#ifeq ($(strip $(MTK_DTAG_DUAL_APN_SUPPORT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_dtag_dual_apn_support=1
#endif
#
## Telstra PDP retry
#ifeq ($(strip $(MTK_TELSTRA_PDP_RETRY_SUPPORT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_fallback_retry_support=1
#endif
#
# RTT support
ifeq ($(strip $(MTK_RTT_SUPPORT)),yes)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES +=  persist.vendor.mtk_rtt_support=1
endif

# sbc security
ifeq ($(strip $(MTK_SECURITY_SW_SUPPORT)), yes)
  PRODUCT_PACKAGES += libsec
  PRODUCT_PACKAGES += sbchk
  PRODUCT_PACKAGES += S_ANDRO_SFL.ini
  PRODUCT_PACKAGES += S_SECRO_SFL.ini
  PRODUCT_PACKAGES += sec_chk.sh
  PRODUCT_PACKAGES += AC_REGION
endif

PRODUCT_COPY_FILES += frameworks/av/media/libeffects/data/audio_effects.conf:system/etc/audio_effects.conf

ifeq ($(strip $(MSSI_MTK_MOBILE_MANAGEMENT)), yes)
  ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
    ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
      ifneq ($(strip $(MTK_GMO_RAM_OPTIMIZE)), yes)
        ifneq ($(strip $(BUILD_GMS)), yes)
          PRODUCT_PACKAGES += NetworkDataController
          PRODUCT_PACKAGES += NetworkDataControllerService
          PRODUCT_PACKAGES += AutoBootController
          PRODUCT_PACKAGES += MtkQuickSearchBox
        endif
      endif
    endif
  endif
endif

ifneq ($(strip $(MTK_GMO_RAM_OPTIMIZE)), yes)
  ifneq ($(strip $(TARGET_BUILD_VARIANT)),user)
    PRODUCT_PACKAGES += NwMonitor
  endif
endif

# AOSP NFC
PRODUCT_PACKAGES += com.android.nfc_extras

# ST NFC
ifeq ($(strip $(MSSI_NFC_CHIP_SUPPORT)), yes)
  include vendor/mediatek/proprietary/frameworks/opt/ST-Extension/NfcDeviceConfig.mk
endif

## IRTX HAL CORE
#ifeq (yes,$(strip $(MTK_IRTX_SUPPORT)))
#    DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_ir.xml
#    PRODUCT_PACKAGES += android.hardware.ir@1.0-service
#    PRODUCT_PACKAGES += android.hardware.ir@1.0-impl
#else
#ifeq (yes,$(strip $(MTK_IRTX_PWM_SUPPORT)))
#    DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_ir.xml
#    PRODUCT_PACKAGES += android.hardware.ir@1.0-service
#    PRODUCT_PACKAGES += android.hardware.ir@1.0-impl
#endif
#endif

#ifeq ($(strip $(MTK_CROSSMOUNT_SUPPORT)),yes)
#  PRODUCT_PACKAGES += com.mediatek.crossmount.discovery
#  PRODUCT_PACKAGES += com.mediatek.crossmount.discovery.xml
#  PRODUCT_PACKAGES += CrossMount
#  PRODUCT_PACKAGES += com.mediatek.crossmount.adapter
#  PRODUCT_PACKAGES += com.mediatek.crossmount.adapter.xml
#  PRODUCT_PACKAGES += CrossMountSettings
#  PRODUCT_PACKAGES += CrossMountSourceCamera
#  PRODUCT_PACKAGES += CrossMountStereoSound
#  PRODUCT_PACKAGES += libcrossmount
#  PRODUCT_PACKAGES += libcrossmount_jni
#  PRODUCT_PACKAGES += sensors.virtual
#  PRODUCT_PACKAGES += SWMountViewer
#endif

$(call inherit-product-if-exists, frameworks/base/data/videos/FrameworkResource.mk)
ifeq ($(strip $(MTK_LIVE_PHOTO_SUPPORT)), yes)
  PRODUCT_PACKAGES += com.mediatek.effect
  PRODUCT_PACKAGES += com.mediatek.effect.xml
endif

ifeq ($(strip $(MTK_MULTICORE_OBSERVER_APP)), yes)
  PRODUCT_PACKAGES += MultiCoreObserver
endif

## for Search, ApplicationsProvider provides apps search
#PRODUCT_PACKAGES += ApplicationsProvider

  PRODUCT_PACKAGES += libnativecheck-jni


# for mediatek-res
PRODUCT_PACKAGES += mediatek-res

# for TER service
PRODUCT_PACKAGES += terservice
PRODUCT_PACKAGES_ENG += tertestclient
#ifeq ($(strip $(MTK_TER_SERVICE)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += vendor.ter.service.enable=1
#endif

# for IoctlFuzzer (MediaTek internal-use)
#PRODUCT_PACKAGES_ENG += ioctl_fuzzer

#PRODUCT_PROPERTY_OVERRIDES += ro.vendor.wfd.dummy.enable=1
#PRODUCT_PROPERTY_OVERRIDES += ro.vendor.wfd.iframesize.level=0

#ifeq ($(strip $(EVDO_IR_SUPPORT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += \
#    vendor.ril.evdo.irsupport=1
#endif
#
#ifeq ($(strip $(EVDO_DT_SUPPORT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += \
#    ril.evdo.dtsupport=1
#endif

# for libudf
ifeq ($(strip $(MSSI_MTK_USER_SPACE_DEBUG_FW)),yes)
PRODUCT_PACKAGES += libudf
PRODUCT_PACKAGES_ENG += init.preload.rc
PRODUCT_PACKAGES_ENG += malloc_debug_option.rc
#PRODUCT_PACKAGES += libudf.vendor
endif

#PRODUCT_COPY_FILES += $(MTK_TARGET_PROJECT_FOLDER)/ProjectConfig.mk:$(TARGET_COPY_OUT_VENDOR)/data/misc/ProjectConfig.mk:mtk

#ifeq ($(strip $(MTK_BICR_SUPPORT)), yes)
#PRODUCT_COPY_FILES += $(LOCAL_PATH)/iAmCdRom.iso:$(TARGET_COPY_OUT_VENDOR)/etc/iAmCdRom.iso:mtk
#endif

ifeq ($(strip $(MSSI_TRUSTONIC_TEE_SUPPORT)), yes)
  PRODUCT_COPY_FILES += \
      vendor/mediatek/proprietary/trustzone/trustonic/system_app/mobicore/common/public.libraries-trustonic.txt:system/etc/public.libraries-trustonic.txt

  PRODUCT_PACKAGES += libTeeClient
  PRODUCT_PACKAGES += libMcRegistry
  PRODUCT_PACKAGES += libteeservice_client.trustonic
  PRODUCT_PACKAGES += TeeService
  PRODUCT_PACKAGES += libTeeServiceJni

  ifeq ($(strip $(MSSI_MTK_TEE_TRUSTED_UI_SUPPORT)), yes)
    PRODUCT_PACKAGES += SamplePinpadGP
  endif
endif

#PRODUCT_COPY_FILES += \
#      $(LOCAL_PATH)/public.libraries.vendor.txt:$(TARGET_COPY_OUT_VENDOR)/etc/public.libraries.txt:mtk

#ifeq ($(strip $(MICROTRUST_TEE_SUPPORT)), yes)
#  PRODUCT_PACKAGES += teei_daemon
#  PRODUCT_PACKAGES += libmtee
#  PRODUCT_PACKAGES += libTEECommon
#  PRODUCT_PACKAGES += kmsetkey.default
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_microtrust_tee_support=1
#  PRODUCT_PACKAGES += ut_client_api_daemon
#  PRODUCT_PACKAGES += libut_capi_daemon
#  PRODUCT_PACKAGES += vendor.microtrust.hardware.capi@2.0-service
#  DEVICE_MANIFEST_FILE += vendor/mediatek/proprietary/trustzone/microtrust/source/common/manifest.microtrust.xml
#endif

#ifeq ($(strip $(MTK_SEC_VIDEO_PATH_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_sec_video_path_support=1
#  ifeq ($(strip $(MTK_IN_HOUSE_TEE_SUPPORT)), yes)
#    PRODUCT_PACKAGES += lib_uree_mtk_video_secure_al
#  endif
#endif

## DRM key installation
#ifeq ($(strip $(MTK_DRM_KEY_MNG_SUPPORT)), yes)
#  # Since HIDL is not necessary for tablet projects and only tablet keyinstall
#  # supports MTK in-house tee, use MTK_IN_HOUSE_TEE_SUPPORT to separate tablet
#  # and phone projects.
#  ifneq ($(strip $(MTK_IN_HOUSE_TEE_SUPPORT)), yes)
#    PRODUCT_PACKAGES += liburee_meta_drmkeyinstall
#    # HIDL
#    PRODUCT_PACKAGES += vendor.mediatek.hardware.keyinstall@1.0-service
#    PRODUCT_PACKAGES += vendor.mediatek.hardware.keyinstall@1.0-impl
#    DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_keyinstall.xml
#  else
#    # Keymanage HIDL for tablet
#    PRODUCT_PACKAGES += vendor.mediatek.hardware.keymanage@1.0-impl
#    PRODUCT_PACKAGES += vendor.mediatek.hardware.keymanage@1.0-service
#  endif
#endif

## MTK GENIEZONE SUPPORT
#ifeq ($(strip $(MTK_ENABLE_GENIEZONE)), yes)
#  PRODUCT_PACKAGES += libgz_uree
#endif

#################################################
################### Widevine DRM ####################
PRODUCT_PACKAGES += move_widevine_data.sh
#################################################

# MTK connectivity system packages
$(call inherit-product-if-exists, $(LOCAL_PATH)/connectivity/product_package/product_package.mk)

SPMFW_ROOT_DIR := vendor/mediatek/proprietary/hardware/spmfw
#ifneq (yes,$(strip $(SPM_FW_USE_PARTITION)))
#  $(call inherit-product-if-exists,$(SPMFW_ROOT_DIR)/build/product_package.mk)
#else
#  PRODUCT_PACKAGES += spmfw.img
#endif

#MCUPMFW_ROOT_DIR := vendor/mediatek/proprietary/hardware/mcupmfw
#ifeq (yes,$(strip $(MCUPM_FW_USE_PARTITION)))
#  PRODUCT_PACKAGES += mcupmfw.img
#endif

#ifeq ($(strip $(MTK_SENSOR_HUB_SUPPORT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_sensorhub_support=1
#  PRODUCT_PACKAGES += libhwsensorhub \
#                      libsensorhub \
#                      libsensorhub_jni \
#                      sensorhubservice \
#                      libsensorhubservice
#endif

#ifeq ($(strip $(MTK_TC7_FEATURE)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_tc7_feature=1
#endif

##Add for CCCI Lib
#PRODUCT_PACKAGES += libccci_util

#Add for C2Kutils
PRODUCT_PACKAGES += libc2kutils_sys


$(call inherit-product-if-exists, vendor/mediatek/proprietary/external/strongswan/copy_files.mk)

# AudioParamParser
PRODUCT_PACKAGES += libaudio_param_parser-sys
PRODUCT_PACKAGES_DEBUG += audio_param_test-sys


# audio set/get parameter
PRODUCT_PACKAGES += AudioSetParam

PRODUCT_PACKAGES_DEBUG += audiocommand


# Audio Compensation Lib
PRODUCT_PACKAGES += libaudiocompensationfilter

#ifeq ($(strip $(MTK_NTFS_OPENSOURCE_SUPPORT)), yes)
#  PRODUCT_PACKAGES += ntfs-3g
#  PRODUCT_PACKAGES += ntfsfix
#endif

## Add for HetComm feature
#ifeq ($(strip $(MTK_HETCOMM_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_hetcomm_support=1
#  PRODUCT_PACKAGES += HetComm
#endif

#ifeq ($(strip $(MTK_DEINTERLACE_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_deinterlace_support=1
#endif

#ifeq ($(strip $(MTK_MD_DIRECT_TETHERING_SUPPORT)), yes)
#    PRODUCT_PROPERTY_OVERRIDES += ro.mtk_md_direct_tethering=1
#    PRODUCT_PROPERTY_OVERRIDES += ro.tethering.bridge.interface=mdbr0
#    PRODUCT_PROPERTY_OVERRIDES += sys.mtk_md_direct_tether_enable=true
#    PRODUCT_PACKAGES += brctl
#endif

#ifeq ($(strip $(MTK_SWITCH_ANTENNA_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_switch_antenna=1
#endif
#
#ifeq ($(strip $(MTK_TDD_DATA_ONLY_SUPPORT)), yes)
#    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_tdd_data_only_support=1
#endif
#
#ifneq ($(strip $(MTK_MD_SBP_CUSTOM_VALUE)),)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_md_sbp_custom_value=$(strip $(MTK_MD_SBP_CUSTOM_VALUE))
#endif

PRODUCT_PACKAGES += CarrierConfig
PRODUCT_PACKAGES += ONS

## Add for Dynamic-SBP
#ifeq ($(strip $(MTK_DYNAMIC_SBP_SUPPORT)), yes)
#    ifneq ($(strip $(MTK_DYNAMIC_SBP_LEVEL)), )
#          PRODUCT_PROPERTY_OVERRIDES += persist.vendor.radio.mtk_dsbp_support= $(MTK_DYNAMIC_SBP_LEVEL)
#    else
#          PRODUCT_PROPERTY_OVERRIDES += persist.vendor.radio.mtk_dsbp_support=1
#    endif
#endif

## Add for MTK_CT_VOLTE_SUPPORT
#ifeq ($(strip $(MTK_CT_VOLTE_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.mtk_ct_volte_support=1
#endif

## Add for Modem protocol2 capability setting
#ifneq ($(strip $(MTK_PROTOCOL2_RAT_CONFIG)),)
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.radio.mtk_ps2_rat=$(strip $(MTK_PROTOCOL2_RAT_CONFIG))
#endif
#
## Add for Modem protocol3 capability setting
#ifneq ($(strip $(MTK_PROTOCOL3_RAT_CONFIG)),)
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.radio.mtk_ps3_rat=$(strip $(MTK_PROTOCOL3_RAT_CONFIG))
#endif
#
#
#ifeq ($(strip $(MTK_VIBSPK_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_vibspk_support=1
#endif
#
#PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RILMUXD=I
#
## Telephony RIL log configurations
#ifeq ($(strip $(MTK_TELEPHONY_CONN_LOG_CTRL_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += persist.vendor.log.tel_log_ctrl=1
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.AT=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RILC-MTK=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RILC=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxMainThread=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxRoot=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxRilAdapter=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxController=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RILC-RP=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxTransUtils=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxMclDisThread=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxCloneMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxHandlerMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxIdToStr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxDisThread=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxMclStatusMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-Fusion=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcEccNumberController=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcEccNumberUrcHandler=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RilOpProxy=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RILC-OP=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RilOemClient=I
#ifneq ($(strip $(TARGET_BUILD_VARIANT)),eng)
#  # user/userdebug load
#  # V/D/(I/W/E)
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DCT=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkDCT=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-DATA=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.C2K_RIL-DATA=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.GsmCdmaPhone=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RILMD2-SS=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.CapaSwitch=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DSSelector=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DSSelectorOm=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DSSelectorOP01=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DSSelectorOP02=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DSSelectorOP09=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DSSelectorOP18=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DSSelectorUtil=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.SimSwitchOP01=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.SimSwitchOP02=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.SimSwitchOP18=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DcFcMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DC-1=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DC-2=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RetryManager=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.IccProvider=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.IccPhoneBookIM=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.AdnRecordCache=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.AdnRecordLoader=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.AdnRecord=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-PHB=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkIccProvider=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkIccPHBIM=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkAdnRecord=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkRecordLoader=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpPhbController=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcPhbReq=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcPhbUrc=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcPhb=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-SMS=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DupSmsFilterExt=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ConSmsFwkExt=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DataOnlySmsFwk=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.VT=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsVTProvider=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.IccCardProxy=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.IsimFileHandler=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.IsimRecords=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.SIMRecords=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.SpnOverride=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.UiccCard=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.UiccController=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-SIM=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.CountryDetector=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.NetworkStats=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.NetworkPolicy=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DataDispatcher=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsService=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.IMS_RILA=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.IMSRILRequest=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsManager=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsApp=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsBaseCommands=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkImsManager=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkImsService=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RP_IMS=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcIms=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcImsConference=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcImsDialog=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcImsCtlUrcHdl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcImsCtlReqHdl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsCall=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsPhone=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsPhoneCall=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsPhoneBase=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsCallSession=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsCallProfile=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsEcbm=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ImsEcbmProxy=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.OperatorUtils=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.WfoApp=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.GsmCdmaConn=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.GsmCdmaPhone=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.Phone=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-CC=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpCallControl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpAudioControl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.GsmCallTkrHlpr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkPhoneNotifr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkFactory=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkGsmCdmaConn=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RadioManager=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL_Mux=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-OEM=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL_UIM_SOCKET=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RILD=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-RP=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxMessage=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxDebugInfo=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxTimer=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxObject=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.SlotQueueEntry=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxAction=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RFX=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpRadioMessage=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpModemMessage=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.PhoneFactory=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ProxyController=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.SpnOverride=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.SmsPlusCode=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.AutoRegSmsFwk=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.AirplaneHandler=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxDefDestUtils=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxSM=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxSocketSM=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxDT=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpCdmaOemCtrl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpRadioCtrl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpMDCtrl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpCdmaRadioCtrl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpFOUtils=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ExternalSimMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.VsimAdaptor=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MGsmSMSDisp=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MSimSmsIStatus=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MSmsStorageMtr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MSmsUsageMtr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.Mtk_RIL_ImsSms=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkConSmsFwk=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkCsimFH=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkDupSmsFilter=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkIccSmsIntMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkIsimFH=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkRuimFH=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkSIMFH=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkSIMRecords=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkSmsCbHeader=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkSmsManager=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkSmsMessage=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkSpnOverride=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkIccCardProxy=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkUiccCard=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkUiccCardApp=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkUiccCtrl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkUsimFH=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxTransUtils=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpRilClientCtrl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RilMalClient=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpSimController=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkSubCtrl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcEmbmsReq=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcEmbmsUrc=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcEmbmsUtil=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcEmbmsAt=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkEmbmsAdaptor=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RP_DAC=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RP_DC=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RTC_DAC=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxMclDisThread=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxCloneMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxHandlerMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxIdToStr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxDisThread=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxMclStatusMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.NetAgentService=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.NetLnkEventHdlr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcDcCommon=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcDcDefault=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcDC=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RilClient=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcCommSimReq=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcCdmaSimRequest=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcGsmSimRequest=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcCommSimUrc=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcGsmSimUrc=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcCommSimCtrl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcCommSimOpReq=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-Fusion=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcRadioCont=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkRetryManager=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcDcPdnManager=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcDcReqHandler=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcDcUtility=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxIdToMsgId=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxOpUtils=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxMclMessenger=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxRilAdapter=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxFragEnc=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxStatusMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MTKSST=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxRilUtils=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcNwHdlr=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcNwReqHdlr=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcNwRTReqHdlr=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcRatSwHdlr=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcRatSwCtrl=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcNwCtrl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcRadioReq=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcCapa=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcCapa=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpMalController=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.WORLDMODE=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcWp=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcWp=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcOpRadioReq=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxContFactory=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxChannelMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcCdmaSimUrc=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkPhoneNumberUtils=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcOemHandler=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcModeCont=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkPhoneSwitcher=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-Parcel=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-Socket=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-SocListen=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-Netlink=I
#ifeq ($(strip $(TARGET_BUILD_VARIANT)),user)
#  # Only user load
#  # V/D/(I/W/E)
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.CarrierExpressServiceImpl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.CarrierExpressServiceImplExt=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.PhoneConfigurationSettings=I
#endif
#else
#  # eng load
#  # V/(D/I/W/E)
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DCT=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkDCT=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-DATA=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.C2K_RIL-DATA=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RP_DAC=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RP_DC=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RTC_DAC=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpRadioMessage=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpModemMessage=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpCdmaRadioCtrl=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcEmbmsReq=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcEmbmsUrc=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcEmbmsUtil=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcEmbmsAt=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkEmbmsAdaptor=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.ExternalSimMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.VsimAdaptor=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.NetAgentService=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.NetLnkEventHdlr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcDcCommon=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MTKSST=V
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxRilUtils=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxOpUtils=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxMclMessenger=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxRilAdapter=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxStatusMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxCloneMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxFragEnc=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RilMalClient=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RpMalController=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcRadioReq=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcRadioCont=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcOpRadioReq=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RP_DC=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxMessage=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxContFactory=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxChannelMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RmcCdmaSimUrc=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxMclDisThread=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxCloneMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RfxHandlerMgr=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RtcModeCont=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.MtkPhoneSwitcher=V
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-Parcel=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-Socket=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-SocListen=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.RIL-Netlink=I
#endif
## endif for TARGET_BUILD_VARIANT
#else
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.DCT=D
#endif
## endif for MTK_TELEPHONY_CONN_LOG_CTRL_SUPPORT
#
#
## Add for opt_c2k_support
#ifneq ($(strip $(MTK_PROTOCOL1_RAT_CONFIG)),)
#ifneq ($(findstring C,$(strip $(MTK_PROTOCOL1_RAT_CONFIG))),)
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.C2K_AT=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.C2K_RILC=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.C2K_ATConfig=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.LIBC2K_RIL=I
#endif
#endif
#

PRODUCT_COPY_FILES += \
    frameworks/av/services/audiopolicy/config/a2dp_audio_policy_configuration.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/a2dp_audio_policy_configuration.xml \
    frameworks/av/services/audiopolicy/config/usb_audio_policy_configuration.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/usb_audio_policy_configuration.xml \
    frameworks/av/services/audiopolicy/config/r_submix_audio_policy_configuration.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/r_submix_audio_policy_configuration.xml \
    frameworks/av/services/audiopolicy/config/default_volume_tables.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/default_volume_tables.xml \
    frameworks/av/services/audiopolicy/config/audio_policy_configuration.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/audio_policy_configuration.xml \
    frameworks/av/services/audiopolicy/config/audio_policy_volumes.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/audio_policy_volumes.xml \
    frameworks/av/services/audiopolicy/config/audio_policy_configuration_stub.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/audio_policy_configuration_stub.xml \
    frameworks/av/services/audiopolicy/config/hearing_aid_audio_policy_configuration.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/hearing_aid_audio_policy_configuration.xml \
    frameworks/av/services/audiopolicy/config/audio_policy_configuration_bluetooth_legacy_hal.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/audio_policy_configuration_bluetooth_legacy_hal.xml \
    frameworks/av/services/audiopolicy/config/bluetooth_audio_policy_configuration.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/bluetooth_audio_policy_configuration.xml \
    frameworks/av/services/audiopolicy/config/a2dp_in_audio_policy_configuration.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/a2dp_in_audio_policy_configuration.xml \
    frameworks/av/services/audiopolicy/enginedefault/config/example/phone/audio_policy_engine_configuration.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/audio_policy_engine_configuration.xml \
    frameworks/av/services/audiopolicy/enginedefault/config/example/phone/audio_policy_engine_default_stream_volumes.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/audio_policy_engine_default_stream_volumes.xml \
    frameworks/av/services/audiopolicy/enginedefault/config/example/phone/audio_policy_engine_product_strategies.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/audio_policy_engine_product_strategies.xml \
    frameworks/av/services/audiopolicy/enginedefault/config/example/phone/audio_policy_engine_stream_volumes.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/audio_policy_engine_stream_volumes.xml

##Add for video codec customization
#PRODUCT_PROPERTY_OVERRIDES += vendor.mtk.vdec.waitkeyframeforplay=1
#
#ifeq ($(strip $(MTK_EMBMS_SUPPORT)), yes)
#    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_embms_support=1
#endif
#

## Add for USB MIDI
#PRODUCT_COPY_FILES += \
#frameworks/native/data/etc/android.software.midi.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.software.midi.xml

## Add for verified boot
#PRODUCT_COPY_FILES += frameworks/native/data/etc/android.software.verified_boot.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.software.verified_boot.xml

PRODUCT_DEX_PREOPT_BOOT_FLAGS += --no-abort-on-soft-verifier-error

# Add for DuraSpeed
ifeq (yes,$(strip $(MSSI_MTK_DURASPEED_SUPPORT)))
    PRODUCT_PACKAGES += duraspeed
    PRODUCT_PACKAGES += DuraSpeed
    PRODUCT_COPY_FILES += $(LOCAL_PATH)/duraspeed.rc:system/etc/init/duraspeed.rc
endif

## Add for Resolution Switch feature
#ifeq ($(strip $(MTK_RESOLUTION_SWITCH_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_res_switch=1
#endif

# Add for renderscrip
PRODUCT_PACKAGES += libRSCacheDir
PRODUCT_PACKAGES += libRSDriver
PRODUCT_PACKAGES += libRS_internal

# Add for graphics debug
PRODUCT_PACKAGES += libgui_debug

# Add for guiext with BQ monitor
PRODUCT_PACKAGES += libgui_ext

# Add for sf debug
PRODUCT_PACKAGES += libsf_debug

# Add for vsync hint
PRODUCT_PACKAGES += libvsync_hint

# Add for surfaceflinger performance uclamp
PRODUCT_PACKAGES += libsf_perf

# Add for vsync enhance
PRODUCT_PACKAGES += libvsync_enhance

# Add for display dejitter
ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
PRODUCT_PACKAGES += libdisp_dejitter
endif

# Add for Global PQ feature
ifeq ($(strip $(MTK_GLOBAL_PQ_SUPPORT)), yes)
  PRODUCT_PACKAGES += libsurfaceflingerpq
endif

## Add for surfaceflinger default value
#PRODUCT_PROPERTY_OVERRIDES += debug.sf.disable_backpressure=1
#
## Add for Display HDR feature
#ifeq ($(strip $(MTK_HDR_VIDEO_SUPPORT)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_hdr_video_support=1
#endif

#ifeq ($(strip $(MTK_MLC_NAND_SUPPORT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_mlc_nand_support=1
#endif
#ifeq ($(strip $(MTK_TLC_NAND_SUPPORT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_tlc_nand_support=1
#endif

# for sensor multi-hal
ifeq ($(USE_SENSOR_MULTI_HAL), true)
  PRODUCT_COPY_FILES += $(MTK_PROJECT_FOLDER)/hals.conf:system/etc/sensors/hals.conf:mtk
  #PRODUCT_PROPERTY_OVERRIDES += ro.hardware.sensors=$(MTK_BASE_PROJECT)
  #PRODUCT_PACKAGES += sensors.$(MTK_BASE_PROJECT)
endif

## sensor related xml files for CTS
#ifeq ($(strip $(CUSTOM_KERNEL_ACCELEROMETER)),yes)
#  PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.sensor.accelerometer.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.accelerometer.xml
#endif
#
#ifeq ($(strip $(CUSTOM_KERNEL_MAGNETOMETER)),yes)
#  PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.sensor.compass.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.compass.xml
#endif
#
#ifeq ($(strip $(CUSTOM_KERNEL_ALSPS)),yes)
#  PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.sensor.proximity.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.proximity.xml
#  PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.sensor.light.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.light.xml
#else
#  ifeq ($(strip $(CUSTOM_KERNEL_PS)),yes)
#    PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.sensor.proximity.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.proximity.xml
#  endif
#  ifeq ($(strip $(CUSTOM_KERNEL_ALS)),yes)
#    PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.sensor.light.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.light.xml
#  endif
#endif
#
#ifeq ($(strip $(CUSTOM_KERNEL_GYROSCOPE)),yes)
#  PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.sensor.gyroscope.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.gyroscope.xml
#endif
#
#ifeq ($(strip $(CUSTOM_KERNEL_BAROMETER)),yes)
#  PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.sensor.barometer.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.barometer.xml
#endif
#
#ifeq ($(strip $(CUSTOM_KERNEL_HUMIDITY)),yes)
#  PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.sensor.relative_humidity.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.relative_humidity.xml
#endif
#
#ifeq ($(strip $(CUSTOM_KERNEL_STEP_COUNTER)),yes)
#  PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.sensor.stepcounter.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.stepcounter.xml
#endif
#
#ifeq ($(strip $(CUSTOM_KERNEL_STEP_DETECTOR)),yes)
#  PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.sensor.stepdetector.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.stepdetector.xml
#endif
#
## for hifi sensors feature
#ifeq ($(strip $(CUSTOM_HIFI_SENSORS)), yes)
#  PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.sensor.hifi_sensors.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.hifi_sensors.xml
#endif

## for VR high performane feature
#ifeq ($(MTK_VR_HIGH_PERFORMANCE_SUPPORT),yes)
#  PRODUCT_COPY_FILES += frameworks/native/data/etc/android.hardware.vr.high_performance.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.vr.high_performance.xml
#  PRODUCT_PACKAGES += vr.$(MTK_PLATFORM_DIR)
#endif


# Add EmergencyInfo apk to TK load
ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
  PRODUCT_PACKAGES += EmergencyInfo
  ifneq ($(strip $(MSSI_MTK_OVERRIDES_APKS)), no)
    PRODUCT_PACKAGES += MtkEmergencyInfo
  endif
endif

## Add for SKT customization
#ifeq ($(strip $(MTK_KOR_CUSTOMIZATION_SKT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.mtk_kor_customization_skt=1
#  PRODUCT_PROPERTY_OVERRIDES += persist.ril.sim.regmode=0
#endif
#
## Log control for SMS
#ifneq ($(strip $(TARGET_BUILD_VARIANT)),eng)
#  # user/userdebug load
#  # V/D/(I/W/E)
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.CdmaMoSms=I
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.CdmaMtSms=I
#else
#  # eng load
#  # V/(D/I/W/E)
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.CdmaMoSms=D
#  PRODUCT_PROPERTY_OVERRIDES += persist.log.tag.CdmaMtSms=D
#endif
#
## Add for LWA feature support
#ifeq ($(strip $(MTK_LWA_SUPPORT)), yes)
#    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_lwa_support=1
#endif
#
## Add for LWI feature support
#ifeq ($(strip $(MTK_LWI_SUPPORT)), yes)
#    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_lwi_support=1
#endif

# Add for LWA/LWI feature support
ifneq (,$(filter yes,$(strip $(MTK_LWA_SUPPORT)) $(strip $(MTK_LWI_SUPPORT))))
    PRODUCT_PACKAGES += liblwxnative
endif

## Add for FTL feature support
#ifeq ($(strip $(MTK_NAND_MTK_FTL_SUPPORT)), yes)
#   PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_nand_ftl_support=1
#endif
#
## Add for MNTL feature support
#ifeq ($(strip $(MNTL_SUPPORT)), yes)
#   PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mntl_support=1
#endif
#
## whether logd reads kmsg
#PRODUCT_DEFAULT_PROPERTY_OVERRIDES += ro.logd.kernel=false

# MTK internal load or customer eng/userdebug load will buildin log daemon.
# Customer user load default not have MTK log daemon.
# If customer user load want buildin the log daemon, You need set
# MSSI_MTK_LOG_CUSTOMER_SUPPORT to yes, it will buildin log daemon as internal load.
# Each log daemon is decided by its feature option.
# Case: MTK internal load
ifneq ($(wildcard vendor/mediatek/internal/mtklog_enable),)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.mtklog_internal=1
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.customer_logpath=/data
  PRODUCT_PACKAGES += log-handler
  PRODUCT_PACKAGES += loghidlsysservice
  PRODUCT_PACKAGES += liblog_wifi_jni
  HAVE_MSSI_DEBUG_SEPOLICY = yes
  ifeq ($(strip $(MTK_LOG_SUPPORT_GPS)),yes)
    #PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_log_hide_gps=0
  else
    #PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_log_hide_gps=1
  endif
  ifeq ($(strip $(MSSI_MTK_MTKLOGGER_SUPPORT)),yes)
    PRODUCT_PACKAGES += DebugLoggerUI
    ifeq ($(strip $(MTK_BTLOGGER_SUPPORT)),yes)
      PRODUCT_PACKAGES += BtTool
    endif
  endif
  ifeq ($(strip $(MSSI_MTK_NETWORK_LOG_SUPPORT)),yes)
    PRODUCT_PACKAGES += netdiag
    PRODUCT_PACKAGES += trace
  endif
  ifeq ($(strip $(MSSI_MTK_LOG_SUPPORT_MOBILE_LOG)),yes)
    PRODUCT_PACKAGES += mobile_log_d
    ifneq ($(strip $(TARGET_BUILD_VARIANT)), user)
        PRODUCT_PACKAGES += liblogpost
    endif
  endif
  ifeq ($(strip $(MSSI_MTK_CONSYSLOGGER_SUPPORT)),yes)
    PRODUCT_PACKAGES += connsyslogger
  endif
# Add for ModemMonitor(MDM) framework
  ifeq ($(strip $(MSSI_MTK_MODEM_MONITOR_SUPPORT)),yes)
#   DEVICE_MANIFEST_FILE += device/mediatek/common/project_manifest/manifest_mdmonitor.xml
#   PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_modem_monitor_support=1
#   PRODUCT_PACKAGES += \
#     md_monitor \
#     md_monitor_ctrl
    ifneq ($(strip $(MTK_GMO_RAM_OPTIMIZE)), yes)
        PRODUCT_PACKAGES += MDMLSample \
                            MDMConfig  \
                            com.mediatek.mdml
    endif
  endif
  ifeq ($(strip $(MSSI_MTK_AEE_SUPPORT)),yes)
    MSSI_HAVE_AEE_FEATURE = yes
  else
    MSSI_HAVE_AEE_FEATURE = no
  endif
# Case: Customer eng/userdebug load
else ifneq ($(strip $(TARGET_BUILD_VARIANT)),user)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.customer_logpath=/data
  PRODUCT_PACKAGES += log-handler
  PRODUCT_PACKAGES += loghidlsysservice
  PRODUCT_PACKAGES += liblog_wifi_jni
  HAVE_MSSI_DEBUG_SEPOLICY = yes

  ifeq ($(strip $(MTK_LOG_SUPPORT_GPS)),yes)
    #PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_log_hide_gps=0
  else
    #PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_log_hide_gps=1
  endif
  ifeq ($(strip $(MSSI_MTK_MTKLOGGER_SUPPORT)),yes)
    PRODUCT_PACKAGES += DebugLoggerUI
    ifeq ($(strip $(MTK_BTLOGGER_SUPPORT)),yes)
      PRODUCT_PACKAGES += BtTool
    endif
  endif
  ifeq ($(strip $(MSSI_MTK_NETWORK_LOG_SUPPORT)),yes)
    PRODUCT_PACKAGES += netdiag
    PRODUCT_PACKAGES += trace
  endif

  ifeq ($(strip $(MSSI_MTK_LOG_SUPPORT_MOBILE_LOG)),yes)
    PRODUCT_PACKAGES += mobile_log_d
  endif
  ifeq ($(strip $(MSSI_MTK_CONSYSLOGGER_SUPPORT)),yes)
    PRODUCT_PACKAGES += connsyslogger
  endif
# Add for ModemMonitor(MDM) framework
  ifeq ($(strip $(MSSI_MTK_MODEM_MONITOR_SUPPORT)),yes)
#   DEVICE_MANIFEST_FILE += device/mediatek/common/project_manifest/manifest_mdmonitor.xml
#   PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_modem_monitor_support=1
#   PRODUCT_PACKAGES += \
#     md_monitor \
#     md_monitor_ctrl
    ifneq ($(strip $(MTK_GMO_RAM_OPTIMIZE)), yes)
        PRODUCT_PACKAGES += MDMLSample \
                            MDMConfig  \
                            com.mediatek.mdml
    endif
  endif
  ifeq ($(strip $(MSSI_MTK_AEE_SUPPORT)),yes)
    MSSI_HAVE_AEE_FEATURE = yes
  else
    MSSI_HAVE_AEE_FEATURE = no
  endif
# Case: Customer user load and MSSI_MTK_LOG_CUSTOMER_SUPPORT = yes
else ifeq ($(strip $(MSSI_MTK_LOG_CUSTOMER_SUPPORT)),yes)
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.customer_logpath=/data
  PRODUCT_PACKAGES += log-handler
  PRODUCT_PACKAGES += loghidlsysservice
  PRODUCT_PACKAGES += liblog_wifi_jni
  HAVE_MSSI_DEBUG_SEPOLICY = yes

  ifeq ($(strip $(MTK_LOG_SUPPORT_GPS)),yes)
    #PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_log_hide_gps=0
  else
    #PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_log_hide_gps=1
  endif
  ifeq ($(strip $(MSSI_MTK_MTKLOGGER_SUPPORT)),yes)
    PRODUCT_PACKAGES += DebugLoggerUI
    ifeq ($(strip $(MTK_BTLOGGER_SUPPORT)),yes)
      PRODUCT_PACKAGES += BtTool
    endif
  endif
  ifeq ($(strip $(MSSI_MTK_NETWORK_LOG_SUPPORT)),yes)
    PRODUCT_PACKAGES += netdiag
    PRODUCT_PACKAGES += trace
  endif
  ifeq ($(strip $(MSSI_MTK_LOG_SUPPORT_MOBILE_LOG)),yes)
    PRODUCT_PACKAGES += mobile_log_d
  endif
  ifeq ($(strip $(MSSI_MTK_CONSYSLOGGER_SUPPORT)),yes)
    PRODUCT_PACKAGES += connsyslogger
  endif
# Add for ModemMonitor(MDM) framework
  ifeq ($(strip $(MSSI_MTK_MODEM_MONITOR_SUPPORT)),yes)
#   DEVICE_MANIFEST_FILE += device/mediatek/common/project_manifest/manifest_mdmonitor.xml
#   PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_modem_monitor_support=1
#   PRODUCT_PACKAGES += \
#     md_monitor \
#     md_monitor_ctrl
    ifneq ($(strip $(MTK_GMO_RAM_OPTIMIZE)), yes)
        PRODUCT_PACKAGES += MDMLSample \
                            MDMConfig  \
                            com.mediatek.mdml
    endif
  endif
  ifeq ($(strip $(MSSI_MTK_AEE_SUPPORT)),yes)
    MSSI_HAVE_AEE_FEATURE = yes
  else
    MSSI_HAVE_AEE_FEATURE = no
  endif
# Other Case: Customer user load and MSSI_MTK_LOG_CUSTOMER_SUPPORT = no
else
  #PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_log_hide_gps=1
  MSSI_HAVE_AEE_FEATURE = no
  HAVE_MSSI_DEBUG_SEPOLICY = no
endif

# AEE Config
ifeq ($(MSSI_HAVE_AEE_FEATURE),yes)
  ifneq ($(wildcard vendor/mediatek/proprietary/external/aee_config_internal/init.aee.mtk.system.rc),)
$(call inherit-product-if-exists, vendor/mediatek/proprietary/external/aee_config_internal/aee_system.mk)
  else
$(call inherit-product-if-exists, vendor/mediatek/proprietary/external/aee/config_external/aee_system.mk)
  endif
PRODUCT_COPY_FILES += vendor/mediatek/proprietary/external/aee/binary/aee-config:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/aee-config:mtk
PRODUCT_COPY_FILES += vendor/mediatek/proprietary/external/aee/binary/aee-commit:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/aee-commit:mtk
#PRODUCT_COPY_FILES += vendor/mediatek/proprietary/external/aee/binary/aee-config:$(TARGET_COPY_OUT_VENDOR)/etc/aee-config:mtk

PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.have_aee_feature=1
# MRDUMP
PRODUCT_PACKAGES += \
    libmrdump \
    ksyms-query

#vendor bins
#PRODUCT_PACKAGES += aeev
#PRODUCT_PACKAGES += aee_aedv
#PRODUCT_PACKAGES += aee_aedv64
#PRODUCT_PACKAGES += aee_dumpstatev
#PRODUCT_PACKAGES += aee_archivev
#PRODUCT_PACKAGES += rttv
#PRODUCT_PACKAGES += libaedv
PRODUCT_PACKAGES += aee
PRODUCT_PACKAGES += aeedb
PRODUCT_PACKAGES += aee_aed
PRODUCT_PACKAGES += aee_aed64
PRODUCT_PACKAGES += aee_core_forwarder
PRODUCT_PACKAGES += aee_dumpstate
PRODUCT_PACKAGES += rtt
PRODUCT_PACKAGES += aee_v2
PRODUCT_PACKAGES += aeedb_v2
PRODUCT_PACKAGES += aee_aed64_v2
PRODUCT_PACKAGES += aee_core_forwarder_v2
PRODUCT_PACKAGES += aee_dumpstate_v2
PRODUCT_PACKAGES += rtt_v2
PRODUCT_PACKAGES += libaed
  ifeq ($(strip $(MTK_BASIC_PACKAGE)), yes)
    PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.aee.basic=yes
    PRODUCT_PACKAGES += DropBoxReceiver
  endif
endif # MSSI_HAVE_AEE_FEATURE
PRODUCT_PACKAGES += libmediatek_exceptionlog


ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
    #PRODUCT_PACKAGES += MtkEmail
endif

#ifeq ($(strip $(MTK_EXCHANGE_SUPPORT)),yes)
#    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_exchange_support=1
#endif

# Modem Log default mode for customer setting
ifeq ($(strip $(MSSI_MTK_MDLOGGER_SUPPORT)), yes)
  ifeq ($(strip $(MTK_MDLOGGER_DEFAUTL_MODE)), 1)
    PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.mdlog.defalut.mode=1
  endif
  ifeq ($(strip $(MTK_MDLOGGER_DEFAUTL_MODE)), 2)
    PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.mdlog.defalut.mode=2
  endif
  ifeq ($(strip $(MTK_MDLOGGER_DEFAUTL_MODE)), 3)
    PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.mdlog.defalut.mode=3
  endif
    PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.mdlog.flush_log_ratio=72340194296137244
endif

# Modem log daemon built in according to feature option flow.
ifneq ($(wildcard vendor/mediatek/internal/mtklog_enable),)
  HAVE_MSSI_DEBUG_SEPOLICY = yes
  ifeq ($(strip $(MSSI_MTK_MDLOGGER_SUPPORT)),yes)
    PRODUCT_PACKAGES += \
      libmdloggerrecycle \
      libmemoryDumpEncoder \
      mdlogger
#    ifneq ($(strip $(MTK_MD1_SUPPORT)),)
#      ifneq ($(strip $(MTK_MD1_SUPPORT)),0)
        PRODUCT_PACKAGES += emdlogger1
        PRODUCT_PACKAGES += libsysenv_system
#      endif
#    endif
#    ifneq ($(strip $(MTK_MD2_SUPPORT)),)
#      ifneq ($(strip $(MTK_MD2_SUPPORT)),0)
        PRODUCT_PACKAGES += emdlogger2
#      endif
#    endif
#    ifneq ($(strip $(MTK_MD5_SUPPORT)),)
#      ifneq ($(strip $(MTK_MD5_SUPPORT)),0)
        PRODUCT_PACKAGES += emdlogger5
#      endif
#    endif
    #  $(call inherit-product-if-exists, vendor/mediatek/proprietary/protect-app/external/emdlogger/usb_port.mk)
    ifneq ($(wildcard device/mediatek/system/common/emdlogger_usb_config.prop),)
      PRODUCT_COPY_FILES += device/mediatek/system/common/emdlogger_usb_config.prop:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/emdlogger_usb_config.prop:mtk
    endif
  endif
  ifneq ($(strip $(MSSI_MTK_MDLOGGER_SUPPORT)),yes)
    ifeq ($(strip $(RAT_CONFIG_C2K_SUPPORT)),yes)
      PRODUCT_PACKAGES += libmdloggerrecycle
    endif
  endif
#  ifeq ($(strip $(RAT_CONFIG_C2K_SUPPORT)),yes)
    PRODUCT_PACKAGES += emdlogger3
#  endif
else ifneq ($(strip $(TARGET_BUILD_VARIANT)),user)
  HAVE_MSSI_DEBUG_SEPOLICY = yes
  ifeq ($(strip $(MSSI_MTK_MDLOGGER_SUPPORT)),yes)
    PRODUCT_PACKAGES += \
      libmdloggerrecycle \
      libmemoryDumpEncoder \
      mdlogger
#    ifneq ($(strip $(MTK_MD1_SUPPORT)),)
#      ifneq ($(strip $(MTK_MD1_SUPPORT)),0)
        PRODUCT_PACKAGES += emdlogger1
        PRODUCT_PACKAGES += libsysenv_system
#      endif
#    endif
#    ifneq ($(strip $(MTK_MD2_SUPPORT)),)
#      ifneq ($(strip $(MTK_MD2_SUPPORT)),0)
        PRODUCT_PACKAGES += emdlogger2
#      endif
#    endif
#    ifneq ($(strip $(MTK_MD5_SUPPORT)),)
#      ifneq ($(strip $(MTK_MD5_SUPPORT)),0)
        PRODUCT_PACKAGES += emdlogger5
#      endif
#    endif
    #  $(call inherit-product-if-exists, vendor/mediatek/proprietary/protect-app/external/emdlogger/usb_port.mk)
    ifneq ($(wildcard device/mediatek/system/common/emdlogger_usb_config.prop),)
      PRODUCT_COPY_FILES += device/mediatek/system/common/emdlogger_usb_config.prop:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/emdlogger_usb_config.prop:mtk
    endif
  endif
  ifneq ($(strip $(MSSI_MTK_MDLOGGER_SUPPORT)),yes)
    ifeq ($(strip $(RAT_CONFIG_C2K_SUPPORT)),yes)
      PRODUCT_PACKAGES += libmdloggerrecycle
    endif
  endif
#  ifeq ($(strip $(RAT_CONFIG_C2K_SUPPORT)),yes)
    PRODUCT_PACKAGES += emdlogger3
#  endif
else ifeq ($(strip $(MSSI_MTK_LOG_CUSTOMER_SUPPORT)),yes)
  HAVE_MSSI_DEBUG_SEPOLICY = yes
  ifeq ($(strip $(MSSI_MTK_MDLOGGER_SUPPORT)),yes)
    PRODUCT_PACKAGES += \
      libmdloggerrecycle \
      libmemoryDumpEncoder \
      mdlogger
#    ifneq ($(strip $(MTK_MD1_SUPPORT)),)
#      ifneq ($(strip $(MTK_MD1_SUPPORT)),0)
        PRODUCT_PACKAGES += emdlogger1
        PRODUCT_PACKAGES += libsysenv_system
        #PRODUCT_PROPERTY_OVERRIDES += ro.vendor.md_log_memdump_wait=15
#      endif
#    endif
#    ifneq ($(strip $(MTK_MD2_SUPPORT)),)
#      ifneq ($(strip $(MTK_MD2_SUPPORT)),0)
        PRODUCT_PACKAGES += emdlogger2
#      endif
#    endif
#    ifneq ($(strip $(MTK_MD5_SUPPORT)),)
#      ifneq ($(strip $(MTK_MD5_SUPPORT)),0)
        PRODUCT_PACKAGES += emdlogger5
#      endif
#    endif
    #  $(call inherit-product-if-exists, vendor/mediatek/proprietary/protect-app/external/emdlogger/usb_port.mk)
    ifneq ($(wildcard device/mediatek/system/common/emdlogger_usb_config.prop),)
      PRODUCT_COPY_FILES += device/mediatek/system/common/emdlogger_usb_config.prop:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/emdlogger_usb_config.prop:mtk
    endif
  endif
  ifneq ($(strip $(MSSI_MTK_MDLOGGER_SUPPORT)),yes)
    ifeq ($(strip $(RAT_CONFIG_C2K_SUPPORT)),yes)
      PRODUCT_PACKAGES += libmdloggerrecycle
    endif
  endif
#  ifeq ($(strip $(RAT_CONFIG_C2K_SUPPORT)),yes)
    PRODUCT_PACKAGES += emdlogger3
#  endif
# Other Case: Customer user load and MTK_LOG_CUSTOMER_SUPPORT = no
else
  HAVE_MSSI_DEBUG_SEPOLICY = no
endif

# Add for RRO
PRODUCT_PACKAGE_OVERLAYS += \
                           $(LOCAL_PATH)/overlay/swphone \
                           $(LOCAL_PATH)/overlay/accdet \
                           $(LOCAL_PATH)/overlay/tether \
                           $(LOCAL_PATH)/overlay/multiuser \
                           $(LOCAL_PATH)/overlay/power \
                           $(LOCAL_PATH)/overlay/wallpaper \
                           $(LOCAL_PATH)/overlay/pq \
                           device/mediatek/system/common/overlay/tcp

PRODUCT_ENFORCE_RRO_TARGETS += framework-res

## Add vendor minijail policy for mediacodec service for Android O
#PRODUCT_COPY_FILES += $(LOCAL_PATH)/seccomp_policy/mediacodec.policy:$(TARGET_COPY_OUT_VENDOR)/etc/seccomp_policy/mediacodec.policy:mtk
#
## Add vendor minijail policy for mediaextractor service for Android O
#PRODUCT_COPY_FILES += $(LOCAL_PATH)/seccomp_policy/mediaextractor.policy:$(TARGET_COPY_OUT_VENDOR)/etc/seccomp_policy/mediaextractor.policy:mtk

# Add for mediatek-telecom-common.jar
ifdef MTK_BASIC_PACKAGE
ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
  ifneq ($(wildcard vendor/mediatek/proprietary/frameworks/opt/telecomm/Android.bp),)
    ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
      PRODUCT_PACKAGES += mediatek-telecom-common
      PRODUCT_BOOT_JARS_EXTRA += mediatek-telecom-common
    endif
  endif
endif
endif
endif

# Add for MtkCarrierConfig
ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
    ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
      ifneq ($(wildcard vendor/mediatek/proprietary/packages/apps/CarrierConfig/Android.bp),)
        PRODUCT_PACKAGES += MtkCarrierConfig
      endif
    endif
endif

ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
    PRODUCT_PACKAGES += MtkCapCtrl
    PRODUCT_PACKAGES += CapCtrlInterface
endif

ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
ifeq ($(strip $(MSSI_MTK_SMART_SWITCH_SUPPORT)), yes)
    PRODUCT_PACKAGES += SmartRatSwitch
endif
endif

PRODUCT_COPY_FILES += $(call add-to-product-copy-files-if-exists,vendor/mediatek/proprietary/frameworks/base/core/java/com/mediatek/amsAal/ams_aal_config.xml:system/etc/ams_aal_config.xml:mtk)

# Add WallpaperPicker or MtkWallpaperPicker based on available source code
ifneq ($(wildcard vendor/mediatek/proprietary/packages/apps/WallpaperPicker/Android.mk),)
    PRODUCT_PACKAGES += MtkWallpaperPicker
else
    PRODUCT_PACKAGES += WallpaperPicker
endif

#ifneq ($(MTK_BUILD_IGNORE_IMS_REPO),yes)
#MTK_IMS_DEPENDENCY_ENABLED := 1
#ifdef CUSTOM_MODEM
#  ifeq ($(strip $(TARGET_BUILD_VARIANT)),eng)
#    MTK_MODEM_MODULE_MAKEFILES := $(foreach item,$(CUSTOM_MODEM),$(firstword $(wildcard vendor/mediatek/proprietary/modem/$(patsubst %_prod,%,$(item))/Android.mk vendor/mediatek/proprietary/modem/$(item)/Android.mk)))
#  else
#    MTK_MODEM_MODULE_MAKEFILES := $(foreach item,$(CUSTOM_MODEM),$(firstword $(wildcard vendor/mediatek/proprietary/modem/$(patsubst %_prod,%,$(item))_prod/Android.mk vendor/mediatek/proprietary/modem/$(item)/Android.mk)))
#  endif
#  MTK_MODEM_APPS_MAKEFILES :=
#  $(foreach f,$(MTK_MODEM_MODULE_MAKEFILES),\
#    $(if $(strip $(MTK_MODEM_APPS_MAKEFILES)),,\
#      $(eval MTK_MODEM_APPS_MAKEFILES := $(wildcard $(patsubst %/Android.mk,%/makefile/product_*.mk,$(f))))\
#    )\
#  )
#  $(foreach f,$(MTK_MODEM_APPS_MAKEFILES),\
#    $(eval $(call inherit-product-if-exists,$(f)))\
#  )
#endif
#endif

#ifeq ($(strip $(MTK_SINGLE_BIN_MODEM_SUPPORT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_single_bin_modem_support=1
#endif

PRODUCT_PACKAGES += libandroid_net

# A/B System updates
ifeq ($(strip $(MTK_AB_OTA_UPDATER)), yes)

# Squashfs config
#BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE := squashfs
#PRODUCT_PACKAGES += mksquashfs
#PRODUCT_PACKAGES += mksquashfsimage.sh
#PRODUCT_PACKAGES += libsquashfs_utils

PRODUCT_PACKAGES += \
update_engine \
update_verifier

PRODUCT_HOST_PACKAGES += \
delta_generator \
shflags \
brillo_update_payload \
bsdiff \
simg2img

PRODUCT_PACKAGES_DEBUG += \
update_engine_client \
bootctl

PRODUCT_PACKAGES += mtk_plpath_utils

## bootctrl HAL and HIDL
#PRODUCT_PACKAGES += \
#        bootctrl.$(MTK_PLATFORM_DIR) \
#        android.hardware.boot@1.0-impl \
#        android.hardware.boot@1.0-service

# A/B OTA dexopt package
PRODUCT_PACKAGES += otapreopt_script

# Tell the system to enable copying odexes from other partition.
PRODUCT_PACKAGES += \
        cppreopts.sh

#PRODUCT_PROPERTY_OVERRIDES += \
#    ro.cp_system_other_odex=1

#DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_boot.xml
endif

-include vendor/mediatek/build/core/releaseBRM_sys.mk

# Add for telephony resource overlay
PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/telephony

#Add for OP07 resource overlay
ifeq (OP07,$(word 1,$(subst _, ,$(OPTR_SPEC_SEG_DEF))))
    PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/operator/OP07/CMAS/
endif

#Add for OP08 resource overlay
ifeq (OP08,$(word 1,$(subst _, ,$(OPTR_SPEC_SEG_DEF))))
    PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/operator/OP08/CMAS/
endif

#Add for OP12 resource overlay
ifeq (OP12,$(word 1,$(subst _, ,$(OPTR_SPEC_SEG_DEF))))
    PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/operator/OP12/CMAS/
endif

#Add for OP20 resource overlay
ifeq (OP20,$(word 1,$(subst _, ,$(OPTR_SPEC_SEG_DEF))))
    PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/operator/OP20/CMAS/
endif

#Add for OP236 resource overlay
ifeq (OP236,$(word 1,$(subst _, ,$(OPTR_SPEC_SEG_DEF))))
    PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/operator/OP236/CMAS/
endif

ifeq ($(strip $(MSSI_MTK_CMAS_SUPPORT)), yes)
    PRODUCT_PACKAGES += CMASReceiver
    PRODUCT_PACKAGES += CmasEM
    PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/operator/OP07/CMAS/
endif

# If telephony add on is supported, add it into Product packages
#TelephonyProvider AOSP code will be replaced by MTK
ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
ifneq ($(wildcard vendor/mediatek/proprietary/packages/providers/Telephony/TelephonyProvider/Android.bp),)
  PRODUCT_PACKAGES += MtkTelephonyProvider
endif
endif

# If telephony add on is supported, add it into Product packages
ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
  # ContactsProvider AOSP code will be replaced by MTK
  ifneq ($(strip $(MSSI_MTK_OVERRIDES_APKS)), no)
    # Disable in tc1 project
    ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
      ifneq ($(wildcard vendor/mediatek/proprietary/packages/providers/ContactsProvider/Android.bp),)
        PRODUCT_PACKAGES += \
            MtkContactsProvider
      endif
    endif
  endif
endif

##netdagent
#PRODUCT_PACKAGES += netdagent
#PRODUCT_PACKAGES += netdc
#DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_netdagent.xml

#used by system/netd
PRODUCT_COPY_FILES += \
        device/mediatek/system/common/oem-iptables-init.sh:system/bin/oem-iptables-init.sh


# Contacts AOSP code will be replaced by MTK
ifneq ($(strip $(MSSI_MTK_OVERRIDES_APKS)), no)
  # If telephony add on is supported, add it into Product packages
  ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
    # Disable in tc1 project
    ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
      ifneq ($(wildcard vendor/mediatek/proprietary/packages/apps/Contacts/Android.bp),)
        PRODUCT_PACKAGES += MtkContacts
        ifeq ($(strip $(MTK_PRODUCT_LINE)), tablet)
          PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/local_account/tablet
        else ifeq ($(strip $(MTK_PRODUCT_LINE)), smart_phone)
          PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/local_account/phone
        endif
        ifneq ($(strip $(BUILD_GMS)), yes)
          PRODUCT_PACKAGES += MtkSimProcessor
        else
          PRODUCT_PACKAGES += GmsSimProcessor
        endif
      endif
    endif
  endif
endif

#netutils-wrapper
PRODUCT_PACKAGES += netutils-wrapper-1.0

# Dialer AOSP code will be replaced by MTK
ifndef MTK_TB_WIFI_3G_MODE
  ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
    ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
      ifneq ($(wildcard vendor/mediatek/proprietary/packages/apps/Dialer/Android.mk),)
        PRODUCT_PACKAGES += MtkDialer
      endif
    endif
  endif
endif

# CalendarProvider AOSP code will be replaced by MTK
ifneq ($(wildcard vendor/mediatek/proprietary/packages/providers/CalendarProvider/Android.mk),)
  PRODUCT_PACKAGES += MtkCalendarProvider
endif

# Calendar AOSP code will be replaced by MTK
ifneq ($(wildcard vendor/mediatek/proprietary/packages/apps/Calendar/Android.mk),)
  PRODUCT_PACKAGES += MtkCalendar
endif

# AOSP DeskClock code will be replaced with MtkDeskClock when vendor code is available
ifneq ($(wildcard vendor/mediatek/proprietary/packages/apps/DeskClock/Android.mk),)
  PRODUCT_PACKAGES += MtkDeskClock
endif

# When telephony add on support, use MtkSystemUI override SystemUI
ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
    ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
        PRODUCT_PACKAGES += MtkSystemUI
    endif
endif


# Stk APP built in according to package.
ifneq ($(strip $(MTK_TB_WIFI_3G_MODE)),WIFI_ONLY)
# if telephony add on not support, no need to install telephony add on related APKs
  ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
    ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
      PRODUCT_PACKAGES += Stk1
    else
      PRODUCT_PACKAGES += Stk
    endif
  else
    PRODUCT_PACKAGES += Stk
  endif
endif

ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
  # privapp-permissions whitelisting
  #PRODUCT_PROPERTY_OVERRIDES += ro.control_privapp_permissions=log
  # Configuration files for mediatek apps
  PRODUCT_COPY_FILES += $(call add-to-product-copy-files-if-exists,vendor/mediatek/proprietary/frameworks/base/data/etc/privapp-permissions-mediatek.xml:system/etc/permissions/privapp-permissions-mediatek.xml)
  PRODUCT_COPY_FILES += $(call add-to-product-copy-files-if-exists,vendor/mediatek/proprietary/frameworks/base/data/etc/system-ext-permissions-mediatek.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/permissions/system-ext-permissions-mediatek.xml)
  PRODUCT_COPY_FILES += $(call add-to-product-copy-files-if-exists,vendor/mediatek/proprietary/frameworks/base/data/etc/product-permissions-mediatek.xml:$(TARGET_COPY_OUT_PRODUCT)/etc/permissions/product-permissions-mediatek.xml)
endif

# If telephony add on is supported, add it into Product packages
# MMSService AOSP code will be replaced by MTK
ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
ifneq ($(wildcard vendor/mediatek/proprietary/packages/services/Mms/Android.bp),)
  PRODUCT_PACKAGES += MtkMmsService
endif
endif
endif

# If telephony add on is supported, add it into Product packages
# TelephonyProvider AOSP code will be replaced by MTK
ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
ifneq ($(wildcard vendor/mediatek/proprietary/packages/providers/TelephonyProvider/Android.bp),)
  PRODUCT_PACKAGES += MtkTelephonyProvider
endif
endif

# Use Mtk Gallery to override AOSP Gallery
    PRODUCT_PACKAGES += Gallery2
    PRODUCT_PACKAGES += MtkGallery2
    PRODUCT_PACKAGES += Gallery2Root
    PRODUCT_PACKAGES += Gallery2Drm
    PRODUCT_PACKAGES += Gallery2Gif
    PRODUCT_PACKAGES += Gallery2Pq
    PRODUCT_PACKAGES += Gallery2PqTool
    PRODUCT_PACKAGES += Gallery2Raw

# DownloadProvider AOSP code will be replaced by MTK
ifneq ($(wildcard vendor/mediatek/proprietary/packages/providers/DownloadProvider/Android.mk),)
  PRODUCT_PACKAGES += MtkDownloadProvider
endif

# DownloadProviderUi AOSP code will be replaced by MTK
ifneq ($(wildcard vendor/mediatek/proprietary/packages/providers/DownloadProvider/ui/Android.mk),)
  PRODUCT_PACKAGES += MtkDownloadProviderUi
endif

# DownloadProviderTests AOSP code will be replaced by MTK
ifneq ($(wildcard vendor/mediatek/proprietary/packages/providers/DownloadProvider/tests/Android.mk),)
  PRODUCT_PACKAGES += MtkDownloadProviderTests
endif

# DocumentsUI AOSP code will be replaced by MTK
ifneq ($(wildcard vendor/mediatek/proprietary/packages/apps/DocumentsUI/Android.mk),)
  PRODUCT_PACKAGES += MtkDocumentsUI
endif

# DocumentsUIAppPerfTests AOSP code will be replaced by MTK
ifneq ($(wildcard vendor/mediatek/proprietary/packages/apps/DocumentsUI/app-perf-tests/Android.mk),)
  PRODUCT_PACKAGES += MtkDocumentsUIAppPerfTests
endif

# DocumentsUIPerfTests AOSP code will be replaced by MTK
ifneq ($(wildcard vendor/mediatek/proprietary/packages/apps/DocumentsUI/perf-tests/Android.mk),)
  PRODUCT_PACKAGES += MtkDocumentsUIPerfTests
endif

# DocumentsUITests AOSP code will be replaced by MTK
ifneq ($(wildcard vendor/mediatek/proprietary/packages/apps/DocumentsUI/tests/Android.mk),)
  PRODUCT_PACKAGES += MtkDocumentsUITests
endif

#MtkSettings override AOSP Settings
ifneq ($(strip $(MSSI_MTK_OVERRIDES_APKS)), no)
  ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
    # Disable in tc1 project
    ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
      PRODUCT_PACKAGES += MtkSettings
    endif
  endif
endif

#For ATM test with WiFi
#ifneq ($(strip $(MTK_GMO_ROM_OPTIMIZE)), yes)
#  PRODUCT_PACKAGES += ATMWifiMeta
#endif

#MtkSettingsProvider override AOSP SettingsProvider
ifneq ($(strip $(MSSI_MTK_OVERRIDES_APKS)), no)
  PRODUCT_PACKAGES += MtkSettingsProvider
endif

#MtkBluetooth override AOSP Bluetooth
ifneq ($(strip $(MSSI_MTK_OVERRIDES_APKS)), no)
  PRODUCT_PACKAGES += MtkBluetooth
endif

#ifeq ($(strip $(CUSTOM_KERNEL_BIOMETRIC_SENSOR)),yes)
#  PRODUCT_PACKAGES += biosensord_nvram
#  PRODUCT_PACKAGES += libbiosensor
#endif

# MtkSystemServices for decouple AOSP systemserver
PRODUCT_PACKAGES += mediatek-services

# Add for PMS support removable system app
ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
  ifeq ($(strip $(MSSI_MTK_CTA_SET)), yes)
    PRODUCT_COPY_FILES += $(call add-to-product-copy-files-if-exists, \
        vendor/mediatek/proprietary/frameworks/base/data/etc/pms_sysapp_removable_system_list.txt:system/etc/permissions/pms_sysapp_removable_system_list.txt)

    PRODUCT_COPY_FILES += $(call add-to-product-copy-files-if-exists, \
        vendor/mediatek/proprietary/frameworks/base/data/etc/pms_sysapp_removable_vendor_list.txt:system/etc/permissions/pms_sysapp_removable_vendor_list.txt)
  endif
endif

# move proprietary mount point to vendor
PRODUCT_PACKAGES += gen_mount_point_for_ab

# Added for CTA Feature
ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
  ifeq ($(strip $(MTK_BSP_PACKAGE)), yes)
    ifeq ($(strip $(MSSI_MTK_MOBILE_MANAGEMENT)), yes)
      ifneq ($(strip $(BUILD_GMS)), yes)
        ifneq ($(strip $(MTK_GMO_RAM_OPTIMIZE)), yes)
          ifneq ($(wildcard vendor/mediatek/proprietary/packages/apps/PermissionController/Android.bp),)
            PRODUCT_PACKAGES += MtkPermissionController
          endif
          ifneq ($(wildcard vendor/mediatek/proprietary/frameworks/opt/cta/Android.bp),)
            PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/cta
            PRODUCT_PACKAGES += mediatek-cta
          endif
        endif
      endif
    endif
  endif
endif

ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
PRODUCT_PACKAGES += Music
endif

## Presence
ifeq ($(strip $(MSSI_MTK_UCE_SUPPORT)), yes)
  PRODUCT_PACKAGES += \
    Presence
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.mtk_uce_support=1
endif

# Rcs
ifeq ($(strip $(MSSI_MTK_RCS_SUPPORT)), yes)
  PRODUCT_PACKAGES += \
    Rcse \
    RcsStack
  PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.vendor.mtk_rcs_support=1
endif

# Rcs UA
ifeq ($(strip $(MSSI_MTK_RCS_UA_SUPPORT)), yes)
  #PRODUCT_PROPERTY_OVERRIDES += persist.vendor.mtk_rcs_ua_support=1
  PRODUCT_PACKAGES += \
    RcsUaService \
    com.mediatek.ims.rcsua \
    com.mediatek.ims.rcsua.xml \
    AutoConfigService \
    \
    \
    \

  #DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_rcs.xml
endif

#Client API feature
ifeq ($(strip $(MSSI_MTK_VZW_CLIENT_API)),yes)
  PRODUCT_PACKAGES += verizon.net.sip
  PRODUCT_PACKAGES += verizon.net.sip.xml
  PRODUCT_PACKAGES += VerizonTestAPK
  PRODUCT_COPY_FILES += vendor/mediatek/proprietary/operator/frameworks/ims/OP12/verizon.net.sip.xml:system/etc/permissions/verizon.net.sip.xml
endif

# adb_r
ifeq ($(strip $(MTK_BUILD_ROOT)), yes)
  PRODUCT_PACKAGES += adbd_r
endif

#ifeq ($(strip $(MTK_HIDL_PROCESS_CONSOLIDATION_ENABLED)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_hidl_consolidation=1
#endif
#
## Camera app
#PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_camera_app_version=$(strip $(MTK_CAMERA_APP_VERSION))
#

PRODUCT_PACKAGES += check-mtk-hidl

## MPE
#ifeq ($(strip $(MTK_MPE_SUPPORT)),yes)
#PRODUCT_COPY_FILES += vendor/mediatek/proprietary/hardware/connectivity/gps/mtk_mnld/etc/mpe.conf:$(TARGET_COPY_OUT_VENDOR)/etc/mpe.conf:mtk
#endif

## For Full Screen Switch
#ifeq ($(strip $(MTK_FULLSCREEN_SWITCH_SUPPORT)), yes)
#    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.fullscreen_switch=1
#    PRODUCT_PACKAGES += FullscreenSwitchService
#    PRODUCT_PACKAGES += FullscreenMode
#    PRODUCT_PACKAGES += FullscreenSwitchProvider
#endif

# Add Identity
TARGET_BOOTLOADER_BOARD_NAME := $(MTK_BASE_PROJECT)

## CONNSYS Log Feature Support
#ifeq ($(strip $(MTK_CONNSYS_DEDICATED_LOG_PATH)), yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.connsys.dedicated.log=1
#endif

# Only build ATCI when it's eng/userdebug load, internal user load, or EM ATCI forcely enabled
# Except for atcid which is needed by ATM
# Don't build AtciService for GMS load.
ifneq ($(TARGET_BUILD_VARIANT),user)
    #PRODUCT_PACKAGES += atci_service
    PRODUCT_PACKAGES += atci_service_sys
    ifneq ($(strip $(BUILD_GMS)), yes)
        PRODUCT_PACKAGES += AtciService
    else
        PRODUCT_PACKAGES += AtciServiceExt
    endif
else
    ifneq ($(wildcard vendor/mediatek/proprietary/frameworks/opt/atci_config/atci_enable),)
        #PRODUCT_PACKAGES += atci_service
        PRODUCT_PACKAGES += atci_service_sys
        ifneq ($(strip $(BUILD_GMS)), yes)
            PRODUCT_PACKAGES += AtciService
        else
            PRODUCT_PACKAGES += AtciServiceExt
        endif
    endif
endif

MTK_AVB_IMG_RELEASE_AUTH = no
ifdef PRODUCT_SHIPPING_API_LEVEL_OVERRIDE
MSSI_PRODUCT_SHIPPING_API_LEVEL_OVERRIDE ?= $(PRODUCT_SHIPPING_API_LEVEL_OVERRIDE)
endif

PRODUCT_SYSTEM_VERITY_PARTITION := /dev/block/by-name/system
#PRODUCT_VENDOR_VERITY_PARTITION := /dev/block/by-name/vendor

## MTK Single Image
PRODUCT_PACKAGES += rsc.xml
PRODUCT_MSSI_MTK_RSC_ROOT_PATH ?= etc/rsc
ifneq ($(wildcard vendor/mediatek/build/sys_tools),)
CURRENT_MSSI_RSC_NAMES := $(PRODUCT_MSSI_MTK_RSC_NAMES)
else
CURRENT_MSSI_RSC_NAMES := $(PRODUCT_MSSI_CUSTOMER_RSC_NAMES)
endif
$(foreach mk,$(CURRENT_MSSI_RSC_NAMES),\
  $(eval mssi_mtk_rsc_name := $(mk))\
  $(eval include device/mediatek/build/tasks/tools/config_mssi_mtk_rsc.mk))

# Here we initializes variable MTK_REGIONAL_OP_PACK based on Carrier express pack
ifdef MSSI_MTK_CARRIEREXPRESS_PACK
  ifneq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),no)

  ifeq ($(strip $(OPTR_SPEC_SEG_DEF)),NONE)
    include device/mediatek/system/common/OpBase.mk
  endif

  # To decide MTK_REGIONAL_OP_PACK
  ifndef MTK_REGIONAL_OP_PACK
    ifeq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),la)
      MTK_REGIONAL_OP_PACK = OP112_SPEC0200_SEGDEFAULT OP120_SPEC0100_SEGDEFAULT OP07_SPEC0510_SEGDEFAULT
    else ifeq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),na)
      MTK_REGIONAL_OP_PACK = OP07_SPEC0407_SEGDEFAULT OP08_SPEC0200_SEGDEFAULT OP12_SPEC0200_SEGDEFAULT OP20_SPEC0200_SEGDEFAULT OP236_SPEC0200_SEGDEFAULT
    else ifeq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),na_tf)
      MTK_REGIONAL_OP_PACK = OP07_SPEC0407_SEGMVNO OP08_SPEC0200_SEGMVNO OP12_SPEC0200_SEGMVNO
    else ifeq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),eu)
      MTK_REGIONAL_OP_PACK = OP15_SPEC0200_SEGDEFAULT
    else ifeq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),ind)
      MTK_REGIONAL_OP_PACK = OP18_SPEC0100_SEGDEFAULT
    else ifeq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),jpn)
      MTK_REGIONAL_OP_PACK = OP17_SPEC0200_SEGDEFAULT
    else ifeq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),mea)
      MTK_REGIONAL_OP_PACK = OP126_SPEC0100_SEGDEFAULT
    else ifeq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),au)
      MTK_REGIONAL_OP_PACK = OP19_SPEC0200_SEGDEFAULT
    else ifeq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),rus)
      MTK_REGIONAL_OP_PACK = OP127_SPEC0200_SEGDEFAULT OP113_SPEC0200_SEGDEFAULT
    else ifeq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),wwop)
      MTK_REGIONAL_OP_PACK = OP15_SPEC0200_SEGDEFAULT OP18_SPEC0100_SEGDEFAULT OP07_SPEC0407_SEGDEFAULT OP08_SPEC0200_SEGDEFAULT OP12_SPEC0200_SEGDEFAULT OP20_SPEC0200_SEGDEFAULT OP236_SPEC0200_SEGDEFAULT
    else ifneq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),no)
      $(error "MSSI_MTK_CARRIEREXPRESS_PACK: $(MSSI_MTK_CARRIEREXPRESS_PACK) not supported")
    endif
  endif

  PRODUCT_PACKAGES += usp_service
  PRODUCT_PACKAGES += libeap-aka
  PRODUCT_PACKAGES += CarrierExpress

  temp_optr := $(OPTR_SPEC_SEG_DEF)
  $(foreach OP_SPEC, $(MTK_REGIONAL_OP_PACK), \
    $(eval OPTR_SPEC_SEG_DEF := $(OP_SPEC)) \
    $(eval OPTR     := $(word 1, $(subst _,$(space),$(OP_SPEC)))) \
    $(eval SPEC     := $(word 2, $(subst _,$(space),$(OP_SPEC)))) \
    $(eval SEG      := $(word 3, $(subst _,$(space),$(OP_SPEC)))) \
    $(eval -include vendor/mediatek/proprietary/operator/legacy/$(OPTR)/$(SPEC)/$(SEG)/optr_apk_config.mk) \
    $(eval $(call inherit-product-if-exists, vendor/mediatek/proprietary/operator/SPEC/$(OPTR)/$(SPEC)/$(SEG)/optr_package_config.mk)))
  OPTR_SPEC_SEG_DEF := $(temp_optr)

  # For CXP txt file generation with android module
  #PRODUCT_PACKAGES += usp-content-OP00
  #PRODUCT_PACKAGES += usp-info
  #PRODUCT_PACKAGES += usp-packages-all
  #PRODUCT_PACKAGES += usp-apks-path-all
  #$(foreach OP_SPEC, $(MTK_REGIONAL_OP_PACK), \
  #  $(eval OP := $(word 1,$(subst _,$(space),$(OP_SPEC)))) \
  #  $(eval PROCUDT_PACKAGES += usp_content-$(OP)) \
  #  $(eval PRODUCT_PACKAGES += usp_apks_path-$(OP)) \
  #)

  endif #ifneq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),no)
endif #ifdef MSSI_MTK_CARRIEREXPRESS_PACK

# For ww RSC
ifneq ($(filter ww,$(CURRENT_MSSI_RSC_NAMES)),)
  ifndef MSSI_MTK_CARRIEREXPRESS_PACK
    MTK_REGIONAL_OP_PACK = OP15_SPEC0200_SEGDEFAULT OP18_SPEC0100_SEGDEFAULT
    temp_optr := $(OPTR_SPEC_SEG_DEF)
    $(foreach OP_SPEC, $(MTK_REGIONAL_OP_PACK), \
      $(eval OPTR_SPEC_SEG_DEF := $(OP_SPEC)) \
      $(eval OPTR     := $(word 1, $(subst _,$(space),$(OP_SPEC)))) \
      $(eval SPEC     := $(word 2, $(subst _,$(space),$(OP_SPEC)))) \
      $(eval SEG      := $(word 3, $(subst _,$(space),$(OP_SPEC)))) \
      $(eval -include vendor/mediatek/proprietary/operator/legacy/$(OPTR)/$(SPEC)/$(SEG)/optr_apk_config.mk) \
      $(eval $(call inherit-product-if-exists, vendor/mediatek/proprietary/operator/SPEC/$(OPTR)/$(SPEC)/$(SEG)/optr_package_config.mk)))
    OPTR_SPEC_SEG_DEF := $(temp_optr)

    # For CXP txt file generation with android module
    #PRODUCT_PACKAGES += usp-content-OP00
    #PRODUCT_PACKAGES += usp-info
    #PRODUCT_PACKAGES += usp-packages-all
    #PRODUCT_PACKAGES += usp-apks-path-all
    #$(foreach OP_SPEC, $(MTK_REGIONAL_OP_PACK), \
    #  $(eval OP := $(word 1,$(subst _,$(space),$(OP_SPEC)))) \
    #  $(eval PROCUDT_PACKAGES += usp_content-$(OP)) \
    #  $(eval PRODUCT_PACKAGES += usp_apks_path-$(OP)) \
    #)
  else
    ifeq ($(strip $(MSSI_MTK_CARRIEREXPRESS_PACK)),no)
      MTK_REGIONAL_OP_PACK = OP15_SPEC0200_SEGDEFAULT OP18_SPEC0100_SEGDEFAULT
      temp_optr := $(OPTR_SPEC_SEG_DEF)
      $(foreach OP_SPEC, $(MTK_REGIONAL_OP_PACK), \
        $(eval OPTR_SPEC_SEG_DEF := $(OP_SPEC)) \
        $(eval OPTR     := $(word 1, $(subst _,$(space),$(OP_SPEC)))) \
        $(eval SPEC     := $(word 2, $(subst _,$(space),$(OP_SPEC)))) \
        $(eval SEG      := $(word 3, $(subst _,$(space),$(OP_SPEC)))) \
        $(eval -include vendor/mediatek/proprietary/operator/legacy/$(OPTR)/$(SPEC)/$(SEG)/optr_apk_config.mk) \
        $(eval $(call inherit-product-if-exists, vendor/mediatek/proprietary/operator/SPEC/$(OPTR)/$(SPEC)/$(SEG)/optr_package_config.mk)))
      OPTR_SPEC_SEG_DEF := $(temp_optr)

    # For CXP txt file generation with android module
      #PRODUCT_PACKAGES += usp-content-OP00
      #PRODUCT_PACKAGES += usp-info
      #PRODUCT_PACKAGES += usp-packages-all
      #PRODUCT_PACKAGES += usp-apks-path-all
      #$(foreach OP_SPEC, $(MTK_REGIONAL_OP_PACK), \
      #  $(eval OP := $(word 1,$(subst _,$(space),$(OP_SPEC)))) \
      #  $(eval PROCUDT_PACKAGES += usp_content-$(OP)) \
      #  $(eval PRODUCT_PACKAGES += usp_apks_path-$(OP)) \
      #)
    endif
  endif
endif

#ifeq (yes,$(MTK_TINYSYS_SCP_SUPPORT))
#PRODUCT_PACKAGES += tinysys-scp
#endif
#

# NeuroPilot NN SDK
#ifeq ($(strip $(MTK_NN_SDK_SUPPORT)), yes)
PRODUCT_PACKAGES += libtflite_mtk
PRODUCT_PACKAGES += libtflite_mtk.mtk
PRODUCT_PACKAGES += libtflite_mtk_static_R
PRODUCT_PACKAGES += libneuropilot_jni_R
PRODUCT_PACKAGES += libneuronusdk_adapter.mtk
PRODUCT_PACKAGES += libnir_neon_driver_ndk.mtk
PRODUCT_PACKAGES += libarmnn_ndk.mtk
PRODUCT_PACKAGES += libcmdl_ndk.mtk
PRODUCT_PACKAGES += TFLiteRunner
PRODUCT_PACKAGES += tflite_np_c_api_test
PRODUCT_PACKAGES += TfliteGeneratedNnapiTest_mtk
PRODUCT_PROPERTY_OVERRIDES += debug.mtk_tflite.target_nnapi=29
PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_nn.option?=A,B,C,D,E,F,G,Z
PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_nn_quant_preferred=1
#endif

# NeuroPilot Hal Util
PRODUCT_PACKAGES += libneuropilot_hal_utils
#PRODUCT_PACKAGES += libneuropilot_hal_utils.vendor

#ifeq ($(strip $(MTK_IMSI_SWITCH_SUPPORT)),yes)
#  PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_imsi_switch_support=1
#endif

##Boot performance
#PRODUCT_COPY_FILES += $(LOCAL_PATH)/bootperf.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/bootperf.rc

## App Resolution Tuner
ifeq ($(strip $(MTK_BSP_PACKAGE)),yes)
  PRODUCT_COPY_FILES += vendor/mediatek/proprietary/frameworks/base/data/etc/resolution_tuner_app_list.xml:system/etc/resolution_tuner_app_list.xml:mtk
endif

# App open msync
ifeq ($(strip $(MTK_BSP_PACKAGE)),yes)
    PRODUCT_COPY_FILES += vendor/mediatek/proprietary/frameworks/base/data/etc/open_msync_app_list.xml:system/etc/open_msync_app_list.xml:mtk
endif

#
## kernel doesn't have HEH filename encryption
#PRODUCT_PROPERTY_OVERRIDES += \
#    ro.crypto.volume.filenames_mode=aes-256-cts

## NeuroPilot NN SDK
#ifeq ($(strip $(MTK_NN_SDK_SUPPORT)), yes)
#ifeq ($(strip $(MTK_VPU_SUPPORT)), yes)
#    PRODUCT_PACKAGES += android.hardware.neuralnetworks@1.1-service-apunn
#    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.mtk_nn_quant_preferred=1
#endif
#ifeq ($(strip $(MTK_GPU_SUPPORT)), yes)
#    PRODUCT_PACKAGES += android.hardware.neuralnetworks@1.1-service-gpunn
#    PRODUCT_PACKAGES += tuner.config
#endif
#ifeq ($(strip $(MTK_VPU_SUPPORT)), yes)
#    ifeq ($(strip $(MTK_GPU_SUPPORT)), yes)
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_gpunn_apunn.xml
#    else
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_apunn.xml
#    endif
#else
#    ifeq ($(strip $(MTK_GPU_SUPPORT)), yes)
#        DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_gpunn.xml
#    endif
#endif
#endif
#ifeq ($(strip $(MTK_FINGERPRINT_SUPPORT)), yes)
#    DEVICE_MANIFEST_FILE += $(LOCAL_PATH)/project_manifest/manifest_fingerprint.xml
#endif
#
## Imgsensor
#PRODUCT_PACKAGES_DEBUG += sentest
#PRODUCT_PACKAGES_DEBUG += eeprom_test

# netlog compress so
PRODUCT_PACKAGES += libcompress

# For Telepony Assist
ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
    ifneq ($(strip $(MTK_TB_WIFI_3G_MODE)), WIFI_ONLY)
        PRODUCT_PACKAGES += MtkTelephonyAssist
    endif
endif

PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.base_build=noah

#Gaming with smooth lte mobile data
ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
    ifeq ($(strip $(MSSI_MTK_GWSD_SUPPORT)), yes)
        PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.mtk_gwsd_support=1
        PRODUCT_PACKAGES += mediatek-gwsd
        PRODUCT_PACKAGES += mediatek-gwsdv2
    endif
endif

#vodata
ifeq ($(strip $(MSSI_MTK_VODATA_SUPPORT)), yes)
    PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.vodata_support=1
    PRODUCT_PACKAGES += mediatek-vodata
endif

ifeq ($(strip $(MSSI_MTK_AUDIO_ADPCM_SUPPORT)), yes)
    PRODUCT_PACKAGES += libmtkadpcmextractor
endif

ifeq ($(strip $(MSSI_MTK_AUDIO_ALAC_SUPPORT)), yes)
    PRODUCT_PACKAGES += libmtkalacextractor
endif

ifeq ($(strip $(MSSI_MTK_AUDIO_APE_SUPPORT)), yes)
    PRODUCT_PACKAGES += libmtkapeextractor
endif

PRODUCT_HOST_PACKAGES += ksyms-query

## PQ HIDL
#PRODUCT_PACKAGES += \
#  vendor.mediatek.hardware.pq@2.2-service \
#  vendor.mediatek.hardware.pq@2.3-impl

# mtk audio/video extractors
ifeq ($(strip $(MSSI_MTK_FLV_PLAYBACK_SUPPORT)), yes)
    PRODUCT_PACKAGES += libmtkflvextractor
endif
ifeq ($(strip $(MSSI_MTK_WMV_PLAYBACK_SUPPORT)), yes)
    PRODUCT_PACKAGES += libmtkasfextractor
endif
ifeq ($(strip $(MSSI_MTK_AVI_PLAYBACK_SUPPORT)), yes)
    PRODUCT_PACKAGES += libmtkaviextractor
endif

# mtk av enhance
PRODUCT_PACKAGES += libmtkavenhancements
PRODUCT_PACKAGES += libmtkmpeg2extractor
PRODUCT_PACKAGES += libmtkmp3extractor

# mtk extractor fuzzers
ifneq ($(filter $(TARGET_BUILD_VARIANT),eng userdebug),)
    ifeq ($(strip $(MSSI_MTK_FLV_PLAYBACK_SUPPORT)), yes)
        PRODUCT_PACKAGES += flv_extractor_fuzzer
    endif
    ifeq ($(strip $(MSSI_MTK_AVI_PLAYBACK_SUPPORT)), yes)
        PRODUCT_PACKAGES += avi_extractor_fuzzer
    endif
    ifeq ($(strip $(MSSI_MTK_WMV_PLAYBACK_SUPPORT)), yes)
        PRODUCT_PACKAGES += asf_extractor_fuzzer
    endif
    PRODUCT_PACKAGES += mtk_mpeg2ts_extractor_fuzzer

    ifeq ($(strip $(MSSI_MTK_AUDIO_ADPCM_SUPPORT)), yes)
        PRODUCT_PACKAGES += adpcm_extractor_fuzzer
    endif
    ifeq ($(strip $(MSSI_MTK_AUDIO_ALAC_SUPPORT)), yes)
        PRODUCT_PACKAGES += alac_extractor_fuzzer
    endif
    ifeq ($(strip $(MSSI_MTK_AUDIO_APE_SUPPORT)), yes)
        PRODUCT_PACKAGES += ape_extractor_fuzzer
    endif
    PRODUCT_PACKAGES += mtkmp3_extractor_fuzzer
endif

# do something for vendor_init
PRODUCT_COPY_FILES += $(LOCAL_PATH)/vendor_init_as_system.rc:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/init/hw/vendor_init_as_system.rc:mtk

# do meta init system module
PRODUCT_COPY_FILES += $(LOCAL_PATH)/meta_init.system.rc:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/init/hw/meta_init.system.rc:mtk

# thumbnail prefer hw codecs
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += media.stagefright.thumbnail.prefer_hw_codecs=true

# thumbnail mode
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += vendor.mtk_thumbnail_optimization=true

# MSI including platform system modules
PRODUCT_PACKAGES += libaudiocomponentengine
PRODUCT_PACKAGES += libaudiodcrflt
PRODUCT_PACKAGES += librtp_jni
PRODUCT_PACKAGES += DeskClock
PRODUCT_PACKAGES += Bluetooth
PRODUCT_PACKAGES += Calendar
PRODUCT_PACKAGES += CertInstaller

ifeq ($(strip $(MTK_OMADRM_SUPPORT)), yes)
    PRODUCT_PACKAGES += DrmProvider
endif

PRODUCT_PACKAGES += Email
PRODUCT_PACKAGES += FusedLocation
PRODUCT_PACKAGES += TelephonyProvider
PRODUCT_PACKAGES += LatinIME
PRODUCT_PACKAGES += Music
PRODUCT_PACKAGES += MusicFX
PRODUCT_PACKAGES += QuickSearchBox
PRODUCT_PACKAGES += Settings
PRODUCT_PACKAGES += SystemUI
PRODUCT_PACKAGES += Updater
PRODUCT_PACKAGES += CalendarProvider
ifneq ($(strip $(MTK_GMO_RAM_OPTIMIZE)), yes)
PRODUCT_PACKAGES += batterywarning
endif
PRODUCT_PACKAGES += Launcher3

ifeq ($(strip $(MTK_GMO_RAM_OPTIMIZE)),yes)
else
  PRODUCT_PACKAGES += MTKThermalManager
  PRODUCT_PACKAGES += thermald
endif

PRODUCT_PACKAGES += libblisrc
PRODUCT_PACKAGES += libnbaio
PRODUCT_PACKAGES += libaudioflinger
#PRODUCT_PACKAGES += liblog
PRODUCT_PACKAGES += wbxml
PRODUCT_PACKAGES += libdrm
PRODUCT_PACKAGES += libFraunhoferAAC
PRODUCT_PACKAGES += audio.a2dp.default
PRODUCT_PACKAGES += libaudio-resampler
PRODUCT_PACKAGES += libmtkplayer
PRODUCT_PACKAGES += librtp_jni
PRODUCT_PACKAGES += libsonivox
PRODUCT_PACKAGES += racoon
PRODUCT_PACKAGES += libipsec
PRODUCT_PACKAGES += libpcap
PRODUCT_PACKAGES += mtpd
PRODUCT_PACKAGES += pppd
PRODUCT_PACKAGES += dnsmasq
PRODUCT_PACKAGES += netd
PRODUCT_PACKAGES += ndc
PRODUCT_PACKAGES += libiprouteutil
PRODUCT_PACKAGES += libnetlink
PRODUCT_PACKAGES += tc
PRODUCT_PACKAGES += e2fsck
PRODUCT_PACKAGES += libext2_blkid
PRODUCT_PACKAGES += libext2_e2p
PRODUCT_PACKAGES += libext2_com_err
PRODUCT_PACKAGES += libext2fs
PRODUCT_PACKAGES += libext2_uuid
PRODUCT_PACKAGES += mke2fs
PRODUCT_PACKAGES += tune2fs
PRODUCT_PACKAGES += badblocks
PRODUCT_PACKAGES += resize2fs
PRODUCT_PACKAGES += make_ext4fs
PRODUCT_PACKAGES += sdcard
PRODUCT_PACKAGES += libext
PRODUCT_PACKAGES += libext4
PRODUCT_PACKAGES += libext6
PRODUCT_PACKAGES += libxtables
PRODUCT_PACKAGES += libip4tc
PRODUCT_PACKAGES += libip6tc
PRODUCT_PACKAGES += boot_logo_updater
PRODUCT_PACKAGES += bootanimation

ifneq (,$(filter yes, $(MSSI_MTK_KERNEL_POWER_OFF_CHARGING)))
    PRODUCT_PACKAGES += kpoc_charger
endif

PRODUCT_PACKAGES += BatteryWarning
PRODUCT_PACKAGES += libpq_cust_mtk
ifneq ($(MTK_BASIC_PACKAGE), yes)
PRODUCT_PACKAGES += libPQjni
PRODUCT_PACKAGES += libPQDCjni
endif
PRODUCT_PACKAGES += libpowerhalwrap
PRODUCT_PACKAGES += libmtkperf_client
PRODUCT_PACKAGES += libperfctl
PRODUCT_PACKAGES += sn

ifndef MTK_TB_WIFI_3G_MODE
PRODUCT_PACKAGES += Dialer
endif

PRODUCT_PACKAGES += CallLogBackup
# CCT
PRODUCT_PACKAGES += camtool
PRODUCT_PACKAGES += libcam.hal3a.cctsvr.v4l2
PRODUCT_PACKAGES += camtool2
#PRODUCT_PACKAGES += jpegtool
PRODUCT_PACKAGES += libmtkcam_cct
PRODUCT_PACKAGES += md_ctrl

#FIXME: storagemanagerd has build error
#PRODUCT_PACKAGES += storagemanagerd

PRODUCT_PACKAGES += libGLES_android

ifeq ($(strip $(BUILD_MTK_LDVT)),yes)
PRODUCT_PACKAGES += ts_uvvf
PRODUCT_PACKAGES += ts_md32
endif

  PRODUCT_PACKAGES += Gallery2
  PRODUCT_PACKAGES += Gallery2Root
  PRODUCT_PACKAGES += Gallery2Drm
  PRODUCT_PACKAGES += Gallery2Gif
  PRODUCT_PACKAGES += Gallery2Pq
  PRODUCT_PACKAGES += Gallery2PqTool
  PRODUCT_PACKAGES += Gallery2Raw
  PRODUCT_PACKAGES += Gallery2SlowMotion
  PRODUCT_PACKAGES += Gallery2StereoEntry
  PRODUCT_PACKAGES += Gallery2StereoCopyPaste
  PRODUCT_PACKAGES += Gallery2StereoBackground
  PRODUCT_PACKAGES += Gallery2StereoFancyColor
  PRODUCT_PACKAGES += Gallery2StereoRefocus
  PRODUCT_PACKAGES += Gallery2PhotoPicker

PRODUCT_PACKAGES += Provision

ifeq ($(strip $(MTK_VT3G324M_SUPPORT)),yes)
PRODUCT_PACKAGES += libmtk_vt_service
PRODUCT_PACKAGES += vtservice
endif

ifeq ($(strip $(MTK_CALENDAR_IMPORTER_APP)), yes)
PRODUCT_PACKAGES += CalendarImporter
endif

ifneq ($(strip $(MTK_CAMERA_APP)), yes)
PRODUCT_PACKAGES += Camera
endif

ifeq ($(strip $(MSSI_MTK_ENGINEERMODE_APP)), yes)
  ifneq ($(wildcard vendor/mediatek/internal/em_enable),)
    PRODUCT_PACKAGES += EngineerMode
    PRODUCT_PACKAGES += libem_support_jni
    PRODUCT_PACKAGES += libem_usb_jni
    PRODUCT_PACKAGES += libem_wifi_jni
    PRODUCT_PACKAGES += libem_audio_jni
    PRODUCT_PACKAGES += libem_aoltest_jni
  else
    #kte modified by <dengli>@<20220106> for <modified for User version can open mtklog >
    #ifneq ($(filter $(TARGET_BUILD_VARIANT),eng userdebug),)
      PRODUCT_PACKAGES += EngineerMode
      PRODUCT_PACKAGES += libem_support_jni
      PRODUCT_PACKAGES += libem_usb_jni
      PRODUCT_PACKAGES += libem_wifi_jni
      PRODUCT_PACKAGES += libem_audio_jni
      PRODUCT_PACKAGES += libem_aoltest_jni
    #endif
  endif


  ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
    ifneq ($(strip $(MSSI_MTK_TC1_COMMON_SERVICE)), yes)
      ifeq ($(strip $(MTK_GMO_ROM_OPTIMIZE)), yes)
        ifeq ($(strip $(TARGET_BUILD_VARIANT)),eng)
           PRODUCT_PACKAGES += EngineerModeSim
           PRODUCT_PACKAGES_DEBUG += CDS_INFO
        endif
      else
        ifneq ($(strip $(TARGET_BUILD_VARIANT)),user)
           PRODUCT_PACKAGES += EngineerModeSim
           PRODUCT_PACKAGES_DEBUG += CDS_INFO
        endif
      endif
    endif
  endif


  ifeq ($(strip $(MTK_GMO_RAM_OPTIMIZE)), yes)
      ifeq ($(strip $(TARGET_BUILD_VARIANT)),eng)
        PRODUCT_PACKAGES += em_svr
      endif
  else
    ifneq ($(wildcard vendor/mediatek/internal/em_enable),)
      PRODUCT_PACKAGES += em_svr
    else
      ifneq ($(filter $(TARGET_BUILD_VARIANT),eng userdebug),)
        PRODUCT_PACKAGES += em_svr
      endif
    endif

  endif
endif

ifneq ($(strip $(MTK_GMO_RAM_OPTIMIZE)), yes)
  PRODUCT_PACKAGES += CapabilityTest
endif

ifneq ($(wildcard vendor/mediatek/internal/em_enable),)
  PRODUCT_PACKAGES += YGPS
else
  #kte modified by <dengli>@<20220115> for <modified for User version add YGPS >
  #ifneq ($(filter $(TARGET_BUILD_VARIANT),eng userdebug),)
    PRODUCT_PACKAGES += YGPS
  #endif
  #kte modified by <dengli>@<20220115> for <modified for User version add YGPS >
endif

ifeq ($(strip $(MTK_BSP_PACKAGE)),yes)
  ifneq ($(wildcard vendor/mediatek/internal/em_enable),)
    PRODUCT_PACKAGES += YGPS
  else
    ifneq ($(filter $(TARGET_BUILD_VARIANT),eng userdebug),)
      PRODUCT_PACKAGES += YGPS
    endif
  endif
endif

ifeq ($(strip $(MSSI_MTK_LIVEWALLPAPER_APP)), yes)
  PRODUCT_PACKAGES += LiveWallpapersPicker
endif

ifeq ($(strip $(MSSI_MTK_SYSTEM_UPDATE_SUPPORT)), yes)
  ifneq ($(strip $(TARGET_BUILD_VARIANT)),user)
    PRODUCT_PACKAGES += SystemUpdate
    PRODUCT_PACKAGES += SystemUpdateAssistant
    PRODUCT_PACKAGES += GoogleOtaBinder
  endif
endif

ifeq ($(strip $(MSSI_MTK_FM_SUPPORT)), yes)
  PRODUCT_PACKAGES += FMRadio
endif

ifeq ($(strip $(MTK_CAM_LOMO_SUPPORT)), yes)
  PRODUCT_PACKAGES += libjni_lomoeffect
endif

PRODUCT_PACKAGES += DownloadProvider

ifeq ($(strip $(MSSI_MTK_TELEPHONY_ADD_ON_POLICY)), 0)
  ifeq ($(strip $(MSSI_MTK_OMACP_SUPPORT)),yes)
    PRODUCT_PACKAGES += Omacp
  endif
endif

ifeq ($(strip $(MTK_OMADRM_SUPPORT)), yes)
  PRODUCT_PACKAGES += libdrmmtkutil
  PRODUCT_PACKAGES += libdcfdecoderjni
  PRODUCT_PACKAGES += libdrmmtkplugin
endif

ifeq ($(strip $(MSSI_MTK_CTA_SET)), yes)
  PRODUCT_PACKAGES += libdrmmtkutil
  PRODUCT_PACKAGES += libdcfdecoderjni
  ifneq ($(strip $(BUILD_GMS)), yes)
    ifneq ($(strip $(MTK_GMO_ROM_OPTIMIZE)), yes)
      PRODUCT_PACKAGES += libdrmctaplugin
      PRODUCT_PACKAGES += DataProtection
    endif
  endif
endif

PRODUCT_PACKAGES += com.android.future.usb.accessory

#tinyalsa tool
ifneq ($(filter $(TARGET_BUILD_VARIANT),eng userdebug),)
  PRODUCT_PACKAGES += tinyplay
  PRODUCT_PACKAGES += tinycap
  PRODUCT_PACKAGES += tinymix
  PRODUCT_PACKAGES += tinyhostless
  PRODUCT_PACKAGES += tinypcminfo
endif

ifeq ($(strip $(MTK_AOD_SUPPORT)), yes)
  PRODUCT_PACKAGES += AlwaysOnDisplay
endif

#PRODUCT_PACKAGES += fs_config_files
PRODUCT_PACKAGES += libmtkavenhancements
PRODUCT_PACKAGES += libmtkmpeg2extractor

#ifneq ($(strip $(MTK_GMO_RAM_OPTIMIZE)), yes)
#  PRODUCT_PACKAGES += GnssDebugReport
#endif

#for tune2fs, mke2fs, fs_mgr
ifeq ($(strip $(MTK_GMO_RAM_OPTIMIZE)),yes)
      PRODUCT_PACKAGES += libext4_utils
      PRODUCT_PACKAGES += libsparse
      PRODUCT_PACKAGES += libext2_quota
endif

# USB AUDIO
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += \
    ro.audio.usb.period_us=16000

####################################################################################################
##
## MTK Diagnostic Monitoring Framework
##
## 1. Diagnostic Monitoring Collector (DMC)
##    - MTK_DMC_SUPPORT: Core implementation of DMC in vendor partition.
##    - MSSI_MTK_DMC_SUPPORT: The APM service in system partition, to collect KPI from Android FWK
##
## 2. DMC Application: Modem Analysis Public Interface (MAPI)
##    - MTK_MAPI_SUPPORT: Provide vendor executables for PC diagnostic tool.
##
## 3. DMC Application: Modem Diagnostic Monitoring Interface (MDMI)
##    - MTK_MDMI_SUPPORT: Defines diagnostic translator for MDMI in vendor partition.
##    - MSSI_MDMI_SUPPORT: MDMI libraries defined in GSMA TS.31 in system partition.
##
####################################################################################################
ifeq ($(strip $(MSSI_MTK_DMC_SUPPORT)), yes)
    PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.system.mtk_dmc_support=1
    PRODUCT_PACKAGES += ApmService
    PRODUCT_PACKAGES += apm-msg-defs
endif

# DMC Application: MDMI
ifeq ($(strip $(MSSI_MTK_MDMI_SUPPORT)), yes)
    PRODUCT_SYSTEM_DEFAULT_PROPERTIES += ro.vendor.system.mtk_mdmi_support=1
    PRODUCT_PACKAGES += libVzw_mdmi_debug
    PRODUCT_PACKAGES += libVzw_mdmi_lte
    PRODUCT_PACKAGES += libVzw_mdmi_gsm
    PRODUCT_PACKAGES += libVzw_mdmi_umts
    PRODUCT_PACKAGES += libVzw_mdmi_wifi
    PRODUCT_PACKAGES += libVzw_mdmi_ims
    PRODUCT_PACKAGES += libVzw_mdmi_commands
    PRODUCT_PACKAGES += libVzw_mdmi_wcdma
    PRODUCT_PACKAGES += libVzw_mdmi_hsupa
    PRODUCT_PACKAGES += libVzw_mdmi_hsdpa
    PRODUCT_PACKAGES += libVzw_mdmi_embms
endif

# DMC Application: MAPI
ifeq ($(strip $(MSSI_MTK_MAPI_SUPPORT)), yes)
    PRODUCT_PROPERTY_OVERRIDES += ro.vendor.system.mtk_mapi_support=1
    PRODUCT_PACKAGES += mdi_redirector
    PRODUCT_PACKAGES += mdi_redirector_ctrl
endif
####################################################################################################

# From Android Q, GMS devices must preload Google signed Mainline module release
ifeq ($(BUILD_GMS), yes)
ifneq ($(wildcard vendor/partner_modules/build),)
    PRODUCT_PACKAGE_OVERLAYS += device/mediatek/system/common/overlay/mainline

    ifneq ($(strip $(MTK_GMO_RAM_OPTIMIZE)), yes)
        ifneq ($(call math_gt_or_eq,$(MSSI_PRODUCT_SHIPPING_API_LEVEL_OVERRIDE),29),)
            # FBE device can support updatable APEX
            # FBE is mandatory for Q new launching device
            # Mainline partner build config - updatable APEX
            PRODUCT_SYSTEM_PROPERTIES += ro.apex.updatable=true
            # MAINLINE_INCLUDE_WIFI_MODULE := true
            MAINLINE_COMPRESS_APEX_ART := true
            MAINLINE_COMPRESS_APEX_MEDIAPROVIDER := true
            $(call inherit-product, vendor/partner_modules/build/mainline_modules.mk)
        else
            # FDE device cannot support updatable APEX
            # P OTA to Q project may be FDE
            # Mainline partner build config - flatten APEX, non low RAM
            OVERRIDE_TARGET_FLATTEN_APEX := true
            PRODUCT_SYSTEM_PROPERTIES += ro.apex.updatable=false
            $(call inherit-product, vendor/partner_modules/build/mainline_modules_flatten_apex.mk)
        endif
    else
	# A-Go doesn't support updatable APEX
        # Mainline partner build config - low RAM
        OVERRIDE_TARGET_FLATTEN_APEX := true
        PRODUCT_SYSTEM_PROPERTIES += ro.apex.updatable=false
        $(call inherit-product, vendor/partner_modules/build/mainline_modules_low_ram.mk)
    endif
endif
endif

# R userspace reboot support
$(call inherit-product, $(SRC_TARGET_DIR)/product/userspace_reboot.mk)

#Network Optimization
PRODUCT_PACKAGES += libnwk_opt_halwrap

# NFC Install ETC.xml when use NFC RSC
ifneq ($(filter nfc,$(CURRENT_MSSI_RSC_NAMES)),)
PRODUCT_COPY_FILES += \
   frameworks/native/data/etc/com.nxp.mifare.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/permissions/com.nxp.mifare.xml:mtk \

# Init.rc files
PRODUCT_COPY_FILES += \
   vendor/mediatek/proprietary/frameworks/opt/ST-Extension/conf/init.system.st21nfc.rc:$(TARGET_COPY_OUT_SYSTEM)/etc/init/hw/init.stnfc.rc:mtk

endif

# Add product modules that not included in AOSP system setting makefiles
PRODUCT_PACKAGES += selinux_policy_nonsystem
PRODUCT_PACKAGES += fs_config_files_product
PRODUCT_PACKAGES += fs_config_dirs_product

ifdef SYS_TARGET_PROJECT_FOLDER
ifeq ($(strip $(MTK_PRODUCT_LINE)),tablet)
    PRODUCT_CHARACTERISTICS := tablet
endif
endif


PRODUCT_PACKAGES += android.hardware.radio@1.0 \
    android.hardware.radio@1.1 \
    android.hardware.radio@1.2 \
    android.hardware.radio@1.3 \
    android.hardware.radio@1.4 \
    android.hardware.radio@1.5 \
    android.hardware.radio@1.6 \
    android.hardware.radio.config@1.0 \
    android.hardware.radio.config@1.1 \
    android.hardware.radio.config@1.2 \
    android.hardware.radio.config@1.3

PRODUCT_PACKAGES += android.hardware.soundtrigger@2.2

PRODUCT_PACKAGES += libapuwarexrp.mtk
PRODUCT_PACKAGES += libapuwarexrp_v2.mtk
PRODUCT_PACKAGES += libapuwareapusys.mtk
PRODUCT_PACKAGES += libapuwareapusys_v2.mtk
PRODUCT_PACKAGES += libapuwareutils.mtk
PRODUCT_PACKAGES += libapuwareutils_v2.mtk
PRODUCT_PACKAGES += libapuwarehmp.mtk
PRODUCT_PACKAGES += libmcv_runtime_usdk.mtk
PRODUCT_PACKAGES += libneuron_graph_delegate.mtk

PRODUCT_PACKAGES += libmvpu_config.mtk
PRODUCT_PACKAGES += libmvpu_config_data.mtk
PRODUCT_PACKAGES += libmvpu_runtime.mtk
PRODUCT_PACKAGES += libmvpu_runtime_pub.mtk
PRODUCT_PACKAGES += libmvpu_pattern.mtk
PRODUCT_PACKAGES += libmvpu_pattern_pub.mtk
PRODUCT_PACKAGES += libmvpu_clc_mvpu_elf.mtk
PRODUCT_PACKAGES += libmvpu_clc_mvpu_utility.mtk
PRODUCT_PACKAGES += libmvpu_clc_mvpu_debuginfo.mtk
PRODUCT_PACKAGES += libmvpu_clc_cl_compiler.mtk
PRODUCT_PACKAGES += libmvpu_clc_vpu_isa.mtk
PRODUCT_PACKAGES += libmvpu_cic_ci_compiler.mtk
PRODUCT_PACKAGES += libmvpu_engine.mtk
PRODUCT_PACKAGES += libmvpu_engine_pub.mtk
PRODUCT_PACKAGES += libmvpuop_mtk_cv.mtk
PRODUCT_PACKAGES += libmvpuop_mtk_nn.mtk

PRODUCT_COPY_FILES += device/mediatek/system/common/public.libraries-mtk.txt:system/etc/public.libraries-mtk.txt

DEVICE_FRAMEWORK_COMPATIBILITY_MATRIX_FILE := device/mediatek/system/common/device_framework_matrix.xml
ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
PRODUCT_DEX_PREOPT_BOOT_IMAGE_PROFILE_LOCATION := frameworks/base/config/boot-image-profile.txt
PRODUCT_DEX_PREOPT_BOOT_IMAGE_PROFILE_LOCATION += vendor/mediatek/proprietary/frameworks/base/config/mtk-boot-image-profile.txt
endif

# Enable FUSE passthrough on the device
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += persist.sys.fuse.passthrough.enable=true

# Configure SurfaceFlinger sf-duration and app-duration for backpressure and latchsignaledbuffer mechanism
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += debug.sf.use_phase_offsets_as_durations=1
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += debug.sf.late.sf.duration=27600000
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += debug.sf.late.app.duration=20000000
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += debug.sf.early.sf.duration=27600000
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += debug.sf.early.app.duration=20000000
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += debug.sf.earlyGl.sf.duration=27600000
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += debug.sf.earlyGl.app.duration=20000000
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += debug.sf.hwc.min.duration=17000000

#Enable ART force early first save profile and set 150s
PRODUCT_SYSTEM_PROPERTIES += \
    dalvik.vm.ps-min-first-save-ms=150000

ifneq ($(strip $(MTK_BASIC_PACKAGE)), yes)
PRODUCT_PACKAGES += libmtk_sf_msync_2_0
endif

#inherit test case
$(call inherit-product-if-exists, vendor/mediatek/tests/system/test_list.mk)

_my_whitelist := \
  $(TARGET_COPY_OUT_DEBUG_RAMDISK)/userdebug_plat_sepolicy.cil \
  $(TARGET_COPY_OUT_VENDOR)/etc/permissions/handheld_core_hardware.xml \

_my_paths := \
  $(TARGET_COPY_OUT_ROOT)/ \
  $(TARGET_COPY_OUT_SYSTEM)/ \
  $(TARGET_COPY_OUT_PRODUCT)/ \
  $(TARGET_COPY_OUT_SYSTEM_EXT)/ \
  $(TARGET_COPY_OUT_VENDOR)/etc/selinux/ \
  $(TARGET_COPY_OUT_VENDOR_RAMDISK)/system/ \
  $(TARGET_COPY_OUT_RECOVERY)/root/system/ \
  $(TARGET_COPY_OUT_DATA)/fuzz/ \
  $(TARGET_COPY_OUT_DATA)/nativetest/ \
  $(TARGET_COPY_OUT_DATA)/nativetest64/ \

ifneq ($(wildcard vendor/mediatek/internal/build),)
MTK_SPLIT_BUILD_CHECKER ?= yes
endif
ifeq ($(MTK_SPLIT_BUILD_CHECKER),yes)
$(call require-artifacts-in-path-relaxed, $(_my_paths), $(_my_whitelist))
endif

# avoids using omx to obtain surface
PRODUCT_SYSTEM_PROPERTIES += debug.stagefright.c2inputsurface=-1

# add mediaserver 64-bit support
PRODUCT_PACKAGES += mediaserver64
PRODUCT_PACKAGES += mediahelper

# add drmserver 64-bit support
PRODUCT_PACKAGES += drmserver64

#kte modified by <dengli>@<20220119> for <add SoundRecorder>
#PRODUCT_PACKAGES += OP01SoundRecorder

#kte modified by <dengli>@<2021119> for <add ExactCalculator>
PRODUCT_PACKAGES += ExactCalculator

PUBLIC_LIBRARIES_ANDROID_BACKUP_EXSIT := $(shell test -f system/core/rootdir/etc/public.libraries.android.backup.txt && echo yes)
ifeq ($(PUBLIC_LIBRARIES_ANDROID_BACKUP_EXSIT),yes)
  $(shell cp system/core/rootdir/etc/public.libraries.android.backup.txt system/core/rootdir/etc/public.libraries.android.txt)
  $(shell rm system/core/rootdir/etc/public.libraries.android.backup.txt)
endif

ifeq ($(strip $(NLSCAN_SUPPORT)), yes)
$(shell mkdir out/target/product/$(MTK_TARGET_PROJECT)/system/bin/ -p)
$(shell cp vendor/Dparty/nlscan/bin/i2c-util out/target/product/$(MTK_TARGET_PROJECT)/system/bin/ )
$(shell mkdir out/target/product/$(MTK_TARGET_PROJECT)/system/lib64/ -p)
ifeq ($(strip $(NLSCAN_I2C_CHANNEL)), i2c6)
$(shell cp vendor/Dparty/nlscan/lib64/libNlscanHostDecodeJni-i2c6.so out/target/product/$(MTK_TARGET_PROJECT)/system/lib64/libNlscanHostDecodeJni.so )
else #default i2c2
$(shell cp vendor/Dparty/nlscan/lib64/libNlscanHostDecodeJni.so out/target/product/$(MTK_TARGET_PROJECT)/system/lib64/ )
endif

$(shell cp vendor/Dparty/nlscan/lib64/libNlscanCameraJava.so out/target/product/$(MTK_TARGET_PROJECT)/system/lib64/ )
$(shell cp vendor/Dparty/nlscan/lib64/libNlscanCamera.so out/target/product/$(MTK_TARGET_PROJECT)/system/lib64/ )
$(shell mkdir out/target/product/$(MTK_TARGET_PROJECT)/system/usr/db/ -p)
$(shell cp vendor/Dparty/nlscan/db/* out/target/product/$(MTK_TARGET_PROJECT)/system/usr/db/ )

$(shell cp system/core/rootdir/etc/public.libraries.android.txt system/core/rootdir/etc/public.libraries.android.backup.txt ) 
$(shell echo libNlscanHostDecodeJni.so 64 >> system/core/rootdir/etc/public.libraries.android.txt )
PRODUCT_PACKAGES += DLScan
endif
# MtkGbaService
PRODUCT_PACKAGES += MtkGbaService
PRODUCT_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay/gba
##add by dhy..
ifeq ($(MSSI_KINGTOP_PTT_APP_SUPPORT),yes)
PRODUCT_PACKAGES += ptt-release
PRODUCT_PACKAGES += pttstresstest-release
endif

#end...

##add by chenyl..
ifeq ($(MSSI_KINGTOP_A118_PTT_APP_SUPPORT),yes)
PRODUCT_PACKAGES += ptt-release-A118
endif
#end...

#kte modified by <dengli>@<20220811> for <add Music apk>
PRODUCT_PACKAGES += MusicMtk
#kte modified by <dengli>@<20220212> for <add MtkBrowser>
PRODUCT_PACKAGES += MtkBrowser

#kte modified by <dengli>@<20220111> for <add KtePcbTest>
PRODUCT_PACKAGES += KtePcbTest

#kte modified by <chensy>@<20221101> for <phone or tablet control> start
KTE_MMI_SAVE_TARGET_PRODUCT := $(KTE_DRV_TARGET_PRODUCT)
$(warning KTE_MMI_SAVE_TARGET_PRODUCT=$(KTE_MMI_SAVE_TARGET_PRODUCT))
kte_mmi_add_prj_mk_file := device/mediateksample/$(KTE_MMI_SAVE_TARGET_PRODUCT)/KTE_MMI_PRJ_CONFIG.mk
ifneq (,$(wildcard $(kte_mmi_add_prj_mk_file)))
    include $(kte_mmi_add_prj_mk_file)
endif
$(warning KTE_MMI_PRODUCT_TYPE_PHONE=$(KTE_MMI_PRODUCT_TYPE_PHONE))
ifeq ($(wildcard kte_custom/save_kte_platform_version_13.txt),)
    ifeq ($(strip $(KTE_MMI_PRODUCT_TYPE_PHONE)),yes)
    PRODUCT_PACKAGES += PDA_FactoryMode
    else
    PRODUCT_PACKAGES += MzTestMode
    PRODUCT_CHARACTERISTICS := tablet
    endif
else
    PRODUCT_PACKAGES += PDA_FactoryMode_13
endif
#kte modified by <chensy>@<20221101> for <phone or tablet control> end

#kte modified by <chensy>@<20221109> for <add SoundRecorder>
PRODUCT_PACKAGES += SoundRecorder

#fota start
ifeq ($(strip $(FOTA_SUPPORT)), yes)
PRODUCT_PACKAGES += FotaApp
endif
ifeq ($(strip $(FOTA_SUPPORT_OVERLAY)), yes)
PRODUCT_PACKAGES += FotaOverlay
endif
#fota end

PRODUCT_PACKAGES += CopyMedia
PRODUCT_PACKAGES += FaceLockSetting

PRODUCT_PACKAGES += ScanHead

#add by lrj
PRODUCT_PACKAGES += AtTest
