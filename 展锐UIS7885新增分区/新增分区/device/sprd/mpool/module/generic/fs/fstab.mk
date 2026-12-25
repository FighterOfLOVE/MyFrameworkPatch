# SPDX-FileCopyrightText: 2016-2023 Unisoc (Shanghai) Technologies Co., Ltd
# SPDX-License-Identifier: LicenseRef-Unisoc-General-1.0

######################## unisoc fstab manual start ##########################
# For detailed instructions, please read file README_fstab.txt
# All variables are prefixed with UNISOC_FSTAB_
# After "mm unisoc-fstab", you can view all fstab files in directory out/target/product/$(TARGET_BOARD)/fstab_tmp
# If the added content does not belong to the common content, then you need to set a variable prefixed with UNISOC_FSTAB_
# Some variables are set in the following path:
# device/sprd/mpool/module/partition/msoc/(chip_name)/(chip_name).mk
# device/sprd/mpool/module/partition/mversion/full/full.mk
# device/sprd/mpool/module/partition/mversion/go/go.mk
######################## unisoc fstab manual end ############################

############################### unisoc fstab first stage ###################################
UNISOC_FSTAB_VENDOR_DLKM ?= false

# vab generally has a slotselect flag
ifeq (v-ab,$(strip $(AB_OTA_VERSION)))
UNISOC_FSTAB_FLAG_SLOTSELECT ?= slotselect
endif

# sec generally has a avb flag
ifeq ($(strip $(BOARD_SECBOOT_CONFIG)),true)
#vbmeta_system check system, system_ext
UNISOC_FSTAB_FLAG_SYSTEM_AVB ?= avb=vbmeta_system
UNISOC_FSTAB_FLAG_SYSTEM_AVB_KEYS ?= avb_keys=/avb/q-gsi.avbpubkey:/avb/r-gsi.avbpubkey:/avb/s-gsi.avbpubkey
#vbmeta_system_ext check vendor_dlkm and systtm_dlkm
UNISOC_FSTAB_FLAG_VENDORDLKM_AVB ?= avb=vbmeta_system_ext
UNISOC_FSTAB_FLAG_SYSTEMDLKM_AVB ?= avb=vbmeta_system_ext
#vbmeta_vendor check vendor
UNISOC_FSTAB_FLAG_VENDOR_AVB ?= avb=vbmeta_vendor
#vbmeta_odm check odm
ifeq (current,$(filter current,$(PRODUCT_PRODUCT_VNDK_VERSION)))
UNISOC_FSTAB_FLAG_ODM_AVB ?= avb=vbmeta_odm
endif
#vbmeta_product check product
UNISOC_FSTAB_FLAG_PRODUCT_AVB ?= avb=vbmeta_product
UNISOC_FSTAB_FLAG_SOCKO_AVB ?= avb=socko
UNISOC_FSTAB_ODMKO_AVB ?= avb=odmko
endif
BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE ?= ext4

UNISOC_FSTAB_FIRST_STAGE ?= \
$(if $(filter erofs,$(BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE)),\
(system /system erofs ro wait,$(UNISOC_FSTAB_FLAG_SYSTEM_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SYSTEM_AVB_KEYS),$(UNISOC_FSTAB_FLAG_SLOTSELECT)) \
(system /system ext4 ro,barrier=1 wait,$(UNISOC_FSTAB_FLAG_SYSTEM_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SYSTEM_AVB_KEYS),$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
$(if $(filter ext4,$(BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE)),\
(system /system ext4 ro,barrier=1 wait,$(UNISOC_FSTAB_FLAG_SYSTEM_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SYSTEM_AVB_KEYS),$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
\
$(if $(filter erofs,$(BOARD_SYSTEM_EXTIMAGE_FILE_SYSTEM_TYPE)),\
(system_ext /system_ext erofs ro wait,$(UNISOC_FSTAB_FLAG_SYSTEM_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
$(if $(filter ext4,$(BOARD_SYSTEM_EXTIMAGE_FILE_SYSTEM_TYPE)),\
(system_ext /system_ext ext4 ro,barrier=1 wait,$(UNISOC_FSTAB_FLAG_SYSTEM_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
\
$(if $(filter erofs,$(BOARD_VENDORIMAGE_FILE_SYSTEM_TYPE)),\
(vendor /vendor erofs ro wait,$(UNISOC_FSTAB_FLAG_VENDOR_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
$(if $(filter ext4,$(BOARD_VENDORIMAGE_FILE_SYSTEM_TYPE)),\
(vendor /vendor ext4 ro,barrier=1 wait,$(UNISOC_FSTAB_FLAG_VENDOR_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
\
$(if $(filter erofs,$(BOARD_ODMIMAGE_FILE_SYSTEM_TYPE)),\
(odm /odm erofs ro wait,$(UNISOC_FSTAB_FLAG_ODM_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
$(if $(filter ext4,$(BOARD_ODMIMAGE_FILE_SYSTEM_TYPE)),\
(odm /odm ext4 ro,barrier=1 wait,$(UNISOC_FSTAB_FLAG_ODM_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
\
$(if $(filter erofs,$(BOARD_PRODUCTIMAGE_FILE_SYSTEM_TYPE)),\
(product /product erofs ro wait,$(UNISOC_FSTAB_FLAG_PRODUCT_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
$(if $(filter ext4,$(BOARD_PRODUCTIMAGE_FILE_SYSTEM_TYPE)),\
(product /product ext4 ro,barrier=1 wait,$(UNISOC_FSTAB_FLAG_PRODUCT_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
\
$(if $(filter erofs,$(BOARD_VENDOR_DLKMIMAGE_FILE_SYSTEM_TYPE)),\
(vendor_dlkm /vendor_dlkm erofs ro wait,$(UNISOC_FSTAB_FLAG_VENDORDLKM_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
$(if $(filter ext4,$(BOARD_VENDOR_DLKMIMAGE_FILE_SYSTEM_TYPE)),\
(vendor_dlkm /vendor_dlkm ext4 noatime,ro,errors=panic wait,$(UNISOC_FSTAB_FLAG_VENDORDLKM_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
\
$(if $(filter erofs,$(BOARD_SYSTEM_DLKMIMAGE_FILE_SYSTEM_TYPE)),\
(system_dlkm /system_dlkm erofs ro wait,$(UNISOC_FSTAB_FLAG_SYSTEMDLKM_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
$(if $(filter ext4,$(BOARD_SYSTEM_DLKMIMAGE_FILE_SYSTEM_TYPE)),\
(system_dlkm /system_dlkm ext4 noatime,ro,errors=panic wait,$(UNISOC_FSTAB_FLAG_SYSTEMDLKM_AVB),logical,first_stage_mount,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
\
/dev/block/by-name/metadata /metadata f2fs nodev,noatime,nosuid wait,formattable,first_stage_mount,check \
/dev/block/by-name/metadata /metadata ext4 nodev,noatime,nosuid,errors=panic wait,formattable,first_stage_mount,check

############################### unisoc fstab second stage ###################################
UNISOC_FSTAB_SRC_USB ?= /devices/platform/soc/soc:*/*.usb/musb-hdrc.*.auto/usb*
UNISOC_FSTAB_SRC_USB2 ?=
UNISOC_FSTAB_SRC_SDCARD ?= /devices/platform/soc/soc:ap-*/*.sdio/mmc_host/mmc1/mmc1:*/block/mmcblk1
UNISOC_FSTAB_FLAG_RESERVE_ROOT_BASE ?= reserve_root=32768,resgid=1065
#UNISOC_FSTAB_FLAG_MNT_USERDATA_COMPRESS ?= compress_cache
#UNISOC_FSTAB_FLAG_MGR_USERDATA_COMPRESS ?= fscompress
UNISOC_FSTAB_FLAG_INLINENCRYPT ?= inlinecrypt
UNISOC_FSTAB_FLAG_FILEENCRYPTION ?= fileencryption=aes-256-xts:aes-256-cts:v2+inlinecrypt_optimized
#UNISOC_FSTAB_FLAG_FILEENCRYPTION ?= fileencryption=aes-256-xts
UNISOC_FSTAB_FLAG_KEYDIRECTORY ?= keydirectory=/metadata/vold/metadata_encryption
UNISOC_FSTAB_BLACKBOX ?= true
UNISOC_FSTAB_WLANPARAM ?= true
# kernel4.14 generally has socko and odmko partition
ifeq (kernel4.14,$(strip $(KERNEL_PATH)))
UNISOC_FSTAB_SOCKO_ODMKO ?= true
else
UNISOC_FSTAB_SOCKO_ODMKO ?= false
endif

UNISOC_FSTAB_SECOND_STAGE ?= \
$(UNISOC_FSTAB_FIRST_STAGE) \
dev/block/by-name/userdata /data ext4 seclabel,noatime,nosuid,nodev,discard,noauto_da_alloc,resuid=10010,resgid=1065,errors=panic,$(UNISOC_FSTAB_FLAG_INLINENCRYPT),nobarrier $(UNISOC_FSTAB_FLAG_FILEENCRYPTION),$(UNISOC_FSTAB_FLAG_KEYDIRECTORY),latemount,wait,check,formattable \
$(UNISOC_FSTAB_SRC_USB) auto vfat defaults voldmanaged=usbdisk:auto \
$(if $(filter %,$(UNISOC_FSTAB_SRC_USB2)),\
($(UNISOC_FSTAB_SRC_USB2) auto vfat defaults voldmanaged=usbdisk:auto),) \
$(UNISOC_FSTAB_SRC_SDCARD) auto vfat defaults voldmanaged=sdcard0:auto,noemulatedsd,encryptable=footer \
/dev/block/by-name/prodnv /mnt/vendor $(BOARD_PRODNVIMAGE_FILE_SYSTEM_TYPE) noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,check \
/dev/block/by-name/cache /cache f2fs noatime,nosuid,nodev,discard wait,check,formattable \
/dev/block/by-name/cache /cache ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,check,formattable \
$(if $(filter true,$(UNISOC_FSTAB_SOCKO_ODMKO)),\
(/dev/block/by-name/socko /mnt/vendor/socko $(BOARD_SOCKOIMAGE_FILE_SYSTEM_TYPE) ro,noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,$(UNISOC_FSTAB_FLAG_SOCKO_AVB),$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
$(if $(filter true,$(UNISOC_FSTAB_SOCKO_ODMKO)),\
(/dev/block/by-name/odmko /mnt/vendor/odmko $(BOARD_ODMKOIMAGE_FILE_SYSTEM_TYPE) ro,noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,$(UNISOC_FSTAB_ODMKO_AVB),$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
/dev/block/by-name/misc /misc emmc defaults defaults \
/dev/block/by-name/blackbox /blackbox ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc check \
$(if $(filter true,$(UNISOC_FSTAB_BLACKBOX)),\
(/dev/block/by-name/blackbox /blackbox f2fs noatime,nosuid,nodev,discard check),) \
/dev/block/by-name/wlanparam /mnt/wlanparam ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc check \
$(if $(filter true,$(UNISOC_FSTAB_WLANPARAM)),\
(/dev/block/by-name/wlanparam /mnt/wlanparam f2fs noatime,nosuid,nodev,discard check),) \
/dev/block/by-name/aoro /mnt/aoro ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc check \

############################### unisoc fstab recovery and tmpfsdata ###################################
UNISOC_FSTAB_RECOVERY_LTEAGDSP ?= false
UNISOC_FSTAB_RECOVERY_LTECDSP ?= false
UNISOC_FSTAB_RECOVERY_LTEDELTANV ?= false
UNISOC_FSTAB_RECOVERY_GNSSBDMODEM ?= false
UNISOC_FSTAB_RECOVERY_VBMETA_PRODUCT ?= false
UNISOC_FSTAB_RECOVERY_VBMETA_SYSTEM_EXT ?= false
UNISOC_FSTAB_RECOVERY_CACHE ?= true
UNISOC_FSTAB_RECOVERY_RECOVERY ?= false
UNISOC_FSTAB_SRC_GNSSMODEM ?= /dev/block/by-name/gnssmodem
#UNISOC_FSTAB_SRC_GNSSMODEM ?= /dev/block/by-name/gpsgl
UNISOC_FSTAB_FLAG_LTEDELTANV_SLOTSELECT ?= defaults

ifeq (v-ab,$(strip $(AB_OTA_VERSION)))
UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT ?= slotselect
else
UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT ?= defaults
UNISOC_FSTAB_RECOVERY_UBOOT_BAK ?= true
UNISOC_FSTAB_RECOVERY_SML_BAK ?= true
UNISOC_FSTAB_RECOVERY_TOS_BAK ?= true
UNISOC_FSTAB_RECOVERY_TEECFG_BAK ?= true
UNISOC_FSTAB_RECOVERY_VBMETA_BAK ?= true
endif

# recovery.fstab and recovery.tmpfsdata.fstab common config
UNISOC_FSTAB_RECOVERY_AND_TMPFSDATA_COMMON ?= \
/dev/block/mmcblk0boot0 /spl emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
/dev/block/mmcblk0boot1 /spl_bk emmc defaults defaults \
/dev/block/by-name/uboot /uboot emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
$(if $(filter true,$(UNISOC_FSTAB_RECOVERY_UBOOT_BAK)),\
(/dev/block/by-name/uboot_bak /uboot_bak emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT)),) \
/dev/block/by-name/sml /sml emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
$(if $(filter true,$(UNISOC_FSTAB_RECOVERY_SML_BAK)),\
(/dev/block/by-name/sml_bak /sml_bak emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT)),) \
/dev/block/by-name/trustos /tos emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
$(if $(filter true,$(UNISOC_FSTAB_RECOVERY_TOS_BAK)),\
(/dev/block/by-name/trustos_bak /tos_bak emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT)),) \
/dev/block/by-name/teecfg /teecfg emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
$(if $(filter true,$(UNISOC_FSTAB_RECOVERY_TEECFG_BAK)),\
(/dev/block/by-name/teecfg_bak /teecfg_bak emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT)),) \
/dev/block/by-name/vbmeta /vbmeta emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
$(if $(filter true,$(UNISOC_FSTAB_RECOVERY_VBMETA_BAK)),\
(/dev/block/by-name/vbmeta_bak /vbmeta_bak emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT)),) \
/dev/block/by-name/vbmeta_system /vbmeta_system emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
/dev/block/by-name/vbmeta_vendor /vbmeta_vendor emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
$(if $(filter true,$(UNISOC_FSTAB_RECOVERY_VBMETA_PRODUCT)),\
(/dev/block/by-name/vbmeta_product /vbmeta_product emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT)),) \
$(if $(filter true,$(UNISOC_FSTAB_RECOVERY_VBMETA_SYSTEM_EXT)),\
(/dev/block/by-name/vbmeta_system_ext /vbmeta_system_ext emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT)),) \
/dev/block/by-name/dtbo /dtbo emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
/dev/block/by-name/l_ldsp /ltedsp emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
/dev/block/by-name/l_gdsp /ltegdsp emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
$(if $(filter true,$(UNISOC_FSTAB_RECOVERY_LTEAGDSP)),\
(/dev/block/by-name/l_agdsp /lteagdsp emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT)),) \
$(if $(filter true,$(UNISOC_FSTAB_RECOVERY_LTECDSP)),\
(/dev/block/by-name/l_cdsp /ltecdsp emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT)),) \
/dev/block/by-name/l_modem /ltemodem emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
/dev/block/by-name/l_fixnv1 /ltefixnv1 emmc defaults defaults \
/dev/block/by-name/l_fixnv2 /ltefixnv2 emmc defaults defaults \
$(if $(filter true,$(UNISOC_FSTAB_RECOVERY_LTEDELTANV)),\
(/dev/block/by-name/l_deltanv /ltedeltanv emmc defaults $(UNISOC_FSTAB_FLAG_LTEDELTANV_SLOTSELECT)),) \
/dev/block/by-name/l_runtimenv1 /lteruntimenv1 emmc defaults defaults \
/dev/block/by-name/l_runtimenv2 /lteruntimenv2 emmc defaults defaults \
/dev/block/by-name/wcnmodem /wcnmodem emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
$(UNISOC_FSTAB_SRC_GNSSMODEM) /gnssmodem emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
$(if $(filter true,$(UNISOC_FSTAB_RECOVERY_GNSSBDMODEM)),\
(/dev/block/by-name/gpsbd /gnssbdmodem emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT)),) \
/dev/block/by-name/pm_sys /pmsys emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
/dev/block/by-name/misc /misc emmc defaults defaults \
/dev/block/by-name/boot /boot emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT) \
$(if $(filter true,$(UNISOC_FSTAB_RECOVERY_RECOVERY)),\
(/dev/block/by-name/recovery /recovery emmc defaults $(UNISOC_FSTAB_FLAG_RECOVERY_SLOTSELECT)),) \
/dev/block/by-name/persist /persist emmc defaults defaults \
/dev/block/by-name/logo /logo emmc defaults defaults \
/dev/block/by-name/fbootlogo /fbootlogo emmc defaults defaults

############################### unisoc fstab recovery ###################################
UNISOC_FSTAB_RECOVERY ?= \
$(UNISOC_FSTAB_RECOVERY_AND_TMPFSDATA_COMMON) \
$(UNISOC_FSTAB_FIRST_STAGE) \
dev/block/by-name/userdata /data ext4 seclabel,noatime,nosuid,nodev,discard,noauto_da_alloc,resuid=10010,resgid=1065,errors=panic,$(UNISOC_FSTAB_FLAG_INLINENCRYPT),nobarrier $(UNISOC_FSTAB_FLAG_FILEENCRYPTION),$(UNISOC_FSTAB_FLAG_KEYDIRECTORY),latemount,wait,check,formattable \
$(if $(filter true,$(UNISOC_FSTAB_SOCKO_ODMKO)),\
(/dev/block/by-name/socko /socko $(BOARD_SOCKOIMAGE_FILE_SYSTEM_TYPE) noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,$(UNISOC_FSTAB_FLAG_SOCKO_AVB),check,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
$(if $(filter true,$(UNISOC_FSTAB_SOCKO_ODMKO)),\
(/dev/block/by-name/odmko /odmko $(BOARD_ODMKOIMAGE_FILE_SYSTEM_TYPE) noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,$(UNISOC_FSTAB_ODMKO_AVB),check,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
/dev/block/by-name/cache /cache f2fs noatime,nosuid,nodev,discard wait,check,formattable \
/dev/block/by-name/cache /cache ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,check,formattable \
/dev/block/by-name/prodnv /mnt/vendor $(BOARD_PRODNVIMAGE_FILE_SYSTEM_TYPE) noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,check \
/dev/block/by-name/wlanparam /mnt/wlanparam ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc check \
/dev/block/by-name/aoro /mnt/aoro ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc check \
/dev/block/mmcblk1p1 /storage/sdcard0 vfat defaults defaults

############################### unisoc fstab tmpfsdata ###################################
UNISOC_FSTAB_TMPFSDATA_SYSTEM_EXT ?= false
UNISOC_FSTAB_TMPFSDATA_PRODUCT ?= false

UNISOC_FSTAB_TMPFSDATA ?= \
$(UNISOC_FSTAB_RECOVERY_AND_TMPFSDATA_COMMON) \
$(if $(filter erofs,$(BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE)),\
(/dev/block/by-name/system /system_root $(BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE) ro wait,$(UNISOC_FSTAB_FLAG_SLOTSELECT)) \
(/dev/block/by-name/system /system_root ext4 ro,barrier=1 wait,$(UNISOC_FSTAB_FLAG_SLOTSELECT)) \
$(if $(filter true,$(UNISOC_FSTAB_TMPFSDATA_SYSTEM_EXT)),\
(/dev/block/by-name/system_ext /system_ext $(BOARD_SYSTEM_EXTIMAGE_FILE_SYSTEM_TYPE) ro wait,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
$(if $(filter true,$(UNISOC_FSTAB_TMPFSDATA_PRODUCT)),\
(/dev/block/by-name/product /product $(BOARD_PRODUCTIMAGE_FILE_SYSTEM_TYPE) ro wait,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
(/dev/block/by-name/vendor /vendor $(BOARD_VENDORIMAGE_FILE_SYSTEM_TYPE) ro wait,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
\
$(if $(filter ext4,$(BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE)),\
(/dev/block/by-name/system /system_root $(BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE) ro,barrier=1 wait,$(UNISOC_FSTAB_FLAG_SLOTSELECT)) \
$(if $(filter true,$(UNISOC_FSTAB_TMPFSDATA_SYSTEM_EXT)),\
(/dev/block/by-name/system_ext /system_ext $(BOARD_SYSTEM_EXTIMAGE_FILE_SYSTEM_TYPE) ro,barrier=1 wait,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
$(if $(filter true,$(UNISOC_FSTAB_TMPFSDATA_PRODUCT)),\
(/dev/block/by-name/product /product $(BOARD_PRODUCTIMAGE_FILE_SYSTEM_TYPE) ro,barrier=1 wait,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
(/dev/block/by-name/vendor /vendor $(BOARD_VENDORIMAGE_FILE_SYSTEM_TYPE) ro,barrier=1 wait,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
\
/dev/block/by-name/cache /cache f2fs noatime,nosuid,nodev,discard wait,check,formattable \
/dev/block/by-name/cache /cache ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,check,formattable \
/dev/block/by-name/prodnv /mnt/vendor $(BOARD_PRODNVIMAGE_FILE_SYSTEM_TYPE) noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,check \
/dev/block/by-name/wlanparam /mnt/wlanparam ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc check \
/dev/block/by-name/aoro /mnt/aoro ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc check \
/dev/block/mmcblk1p1 /storage/sdcard0 vfat defaults defaults

############################### unisoc fstab postinstall ###################################
UNISOC_FSTAB_POSTINSTALL ?= \
$(if $(filter erofs,$(BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE)),\
(system /postinstall erofs ro slotselect_other,logical,avb_keys=/product/etc/security/avb/system_other.avbpubkey),) \
$(if $(filter ext4,$(BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE)),\
(system /postinstall ext4 ro,nosuid,nodev,noexec slotselect_other,logical,avb_keys=/product/etc/security/avb/system_other.avbpubkey),)

############################### unisoc fstab enableswap ###################################
UNISOC_FSTAB_ENABLESWAP ?= \
/dev/block/zram0 none swap defaults $(UNISOC_FSTAB_FLAG_ZRAMSIZE),zram_loopback_path=/data/per_boot/zram_swap,zram_backingdev_size=500M,zram_backing_dev_path=/dev/block/loop0

############################### unisoc fstab cali ###################################
UNISOC_FSTAB_CALI ?= \
$(UNISOC_FSTAB_SRC_USB) auto vfat defaults voldmanaged=usbdisk:auto \
$(UNISOC_FSTAB_SRC_SDCARD) auto vfat defaults voldmanaged=sdcard0:auto,noemulatedsd,encryptable=footer \
/dev/block/by-name/prodnv /mnt/vendor $(BOARD_PRODNVIMAGE_FILE_SYSTEM_TYPE) noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,check \
/dev/block/by-name/cache /cache f2fs noatime,nosuid,nodev,discard wait,check,formattable \
/dev/block/by-name/cache /cache ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,check,formattable \
/dev/block/by-name/metadata /metadata f2fs nodev,noatime,nosuid wait,formattable,first_stage_mount,check \
/dev/block/by-name/wlanparam /mnt/wlanparam ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc check \
/dev/block/by-name/aoro /mnt/aoro ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc check \
/dev/block/by-name/metadata /metadata ext4 nodev,noatime,nosuid,errors=panic wait,formattable,first_stage_mount,check

############################### unisoc fstab factorytest ###################################
UNISOC_FSTAB_FACTORY_METADATA ?= false

UNISOC_FSTAB_FACTORYTEST ?= \
/dev/block/by-name/cache /cache f2fs noatime,nosuid,nodev,discard wait,check,formattable \
/dev/block/by-name/cache /cache ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,check,formattable \
$(UNISOC_FSTAB_SRC_USB) auto vfat defaults voldmanaged=usbdisk:auto \
$(UNISOC_FSTAB_SRC_SDCARD) auto vfat defaults voldmanaged=sdcard0:auto,noemulatedsd,encryptable=footer \
/dev/block/by-name/prodnv /mnt/vendor $(BOARD_PRODNVIMAGE_FILE_SYSTEM_TYPE) noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,check \
/dev/block/by-name/metadata /metadata f2fs nodev,noatime,nosuid wait,formattable,first_stage_mount,check \
/dev/block/by-name/metadata /metadata ext4 nodev,noatime,nosuid,errors=panic wait,formattable,first_stage_mount,check \
/dev/block/by-name/wlanparam /mnt/wlanparam ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc check \
/dev/block/by-name/aoro /mnt/aoro ext4 noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc check \
$(if $(filter true,$(UNISOC_FSTAB_SOCKO_ODMKO)),\
(/dev/block/by-name/socko /mnt/vendor/socko $(BOARD_SOCKOIMAGE_FILE_SYSTEM_TYPE) ro,noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,$(UNISOC_FSTAB_FLAG_SOCKO_AVB),check,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),) \
$(if $(filter true,$(UNISOC_FSTAB_SOCKO_ODMKO)),\
(/dev/block/by-name/odmko /mnt/vendor/odmko $(BOARD_ODMKOIMAGE_FILE_SYSTEM_TYPE) ro,noatime,nosuid,nodev,nomblk_io_submit,noauto_da_alloc wait,$(UNISOC_FSTAB_ODMKO_AVB),check,$(UNISOC_FSTAB_FLAG_SLOTSELECT)),)

