# Find the local dir of the make file
LOGO_GET_LOCAL_DIR = $(patsubst %/,%,$(dir $(word $(words $(MAKEFILE_LIST)),$(MAKEFILE_LIST))))

# makes sure the target dir exists
LOGO_MKDIR = if [ ! -d $(dir $@) ]; then mkdir -p $(dir $@); fi

LOGO_LOCAL_DIR := $(LOGO_GET_LOCAL_DIR)
BOOT_LOGO_DIR := $(subst $(LOGO_DIR)/,,$(LOGO_LOCAL_DIR))
LOGO_BUILDDIR := $(TARGET_LOGO_OUT)

#fix no boot_logo config
#LOCAL_CFLAGS += -DBOOT_LOGO=wvga

ifeq ($(strip $(BOOT_LOGO)),)
  BOOT_LOGO ?= fhdplus2300
endif

ifeq ($(strip $(MTK_LK_CAMERA_SUPPORT)), yes)
  BOOT_LOGO = fhd
endif

$(info BOOT_LOGO = $(BOOT_LOGO))
$(info lk/logo/dir=$(BOOT_LOGO_DIR),builddir=$(LOGO_BUILDDIR))

ifeq ($(HOST_OS),darwin)
LOGO_BMP_TO_RAW := $(LOGO_LOCAL_DIR)/tool/bmp_to_raw.darwin
LOGO_ZPIPE := $(LOGO_LOCAL_DIR)/tool/zpipe.darwin
else
LOGO_BMP_TO_RAW := $(LOGO_LOCAL_DIR)/tool/bmp_to_raw
LOGO_ZPIPE := $(LOGO_LOCAL_DIR)/tool/zpipe
endif

LOGO_EMPTY :=
LOGO_UNDER_LINE := _
LOGO_TEMP := $(strip $(subst $(LOGO_UNDER_LINE), $(LOGO_EMPTY), $(BOOT_LOGO)))
LOGO_COUNT := $(words $(LOGO_TEMP))
BASE_LOGO := $(word $(LOGO_COUNT),$(LOGO_TEMP))
LOGO_EXIST := $(shell if [ -e $(LOGO_LOCAL_DIR)/$(BASE_LOGO) ]; then echo "exist"; else echo "noexist"; fi;)
ifeq ($(LOGO_EXIST), "noexist")
  BASE_LOGO := $(BOOT_LOGO)
endif

LOGO_SUPPORT_PUMP_EXPRESS = no
# ifeq ($(strip $(MTK_PUMP_EXPRESS_SUPPORT)), yes)
#   LOGO_SUPPORT_PUMP_EXPRESS = yes
# else
#   ifeq ($(strip $(MTK_PUMP_EXPRESS_PLUS_SUPPORT)), yes)
#     LOGO_SUPPORT_PUMP_EXPRESS = yes
#   endif
# endif

ifeq ($(strip $(MTK_FAST_CHARGER_TECH)), yes)
  LOGO_SUPPORT_PUMP_EXPRESS = yes
endif

ifeq ($(HOST_OS),darwin)
LOGO_MKIMAGE_TOOL := $(LOGO_DIR)/logo/tool/mkimage.darwin
else
LOGO_MKIMAGE_TOOL := $(LOGO_DIR)/logo/tool/mkimage
endif
LOGO_CFG_FILE := $(call intermediates-dir-for,PACKAGING,img_hdr_logo.cfg)/img_hdr_logo.cfg

BOOT_LOGO_RESOURCE := $(LOGO_BUILDDIR)/$(BOOT_LOGO_DIR)/boot_logo.raw

define generate_logo_executable

ifneq ($(strip $(MACH_TYPE)), 2701)
ifneq ($(strip $(MTK_ALPS_BOX_SUPPORT)), yes)

LOGO_RESOURCE_OBJ_LIST +=   \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_uboot.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_battery.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_low_battery.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_charger_ov.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_num_0.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_num_1.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_num_2.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_num_3.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_num_4.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_num_5.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_num_6.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_num_7.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_num_8.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_num_9.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_num_percent.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_animation_01.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_animation_02.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_animation_03.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_animation_04.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_animation_05.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_animation_06.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_animation_07.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_animation_08.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_animation_09.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_animation_10.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_10_01.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_10_02.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_10_03.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_10_04.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_10_05.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_10_06.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_10_07.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_10_08.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_10_09.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_10_10.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_bg.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_img.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_bat_100.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_kernel.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_low_battery01.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_low_battery02.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_low_battery_remind.raw
endif
endif

ifeq ($(strip $(LOGO_SUPPORT_PUMP_EXPRESS)), yes)

LOGO_RESOURCE_OBJ_LIST +=   \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_100.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_ani-01.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_ani-02.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_ani-03.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_ani-04.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_ani-05.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_ani-06.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_00.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_01.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_02.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_03.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_04.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_05.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_06.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_07.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_08.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_09.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_fast_charging_percent.raw
endif

ifeq ($(strip $(MTK_WIRELESS_CHARGER_SUPPORT)), yes)
LOGO_RESOURCE_OBJ_LIST +=   \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_num_00.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_num_01.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_num_02.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_num_03.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_num_04.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_num_05.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_num_06.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_num_07.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_num_08.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_num_09.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_num_percent.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_10_0.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_10_1.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_10_2.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_10_3.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_30_0.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_30_1.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_30_2.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_30_3.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_60_0.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_60_1.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_60_2.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_60_3.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_90_0.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_90_1.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_90_2.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_90_3.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_0.raw \
            $(BOOT_LOGO_DIR)/$(1)/$(1)_wireless_bat_100.raw
endif
endef
$(foreach BASE_LOGO,$(BOOT_LOGO),$(eval $(call generate_logo_executable,$(BASE_LOGO))))

# KTE added for KTE_MMI_BOOT_SWITCH (always append KTE resources)
include $(LOGO_LOCAL_DIR)/kte_logo_switch.mk

$(LOGO_CFG_FILE):
	@$(LOGO_MKDIR)
	@echo "NAME = logo" > $@

$(BOOT_LOGO_RESOURCE): $(addprefix $(LOGO_BUILDDIR)/,$(LOGO_RESOURCE_OBJ_LIST)) $(LOGO_ZPIPE)
	@$(LOGO_MKDIR)
	@echo "zpiping $@"
	$(LOGO_ZPIPE) -l 9 $@ $(addprefix $(LOGO_BUILDDIR)/,$(LOGO_RESOURCE_OBJ_LIST))

$(BUILT_LOGO_TARGET): $(BOOT_LOGO_RESOURCE) $(LOGO_CFG_FILE) $(LOGO_MKIMAGE_TOOL)
	@echo "MKING $@ start"
	@echo $^
	@$(LOGO_MKDIR)
	@$(LOGO_MKIMAGE_TOOL) $(BOOT_LOGO_RESOURCE) $(LOGO_CFG_FILE) > $@

define build-raw-file-from-bmp-file
$(LOGO_BUILDDIR)/$(1): $(LOGO_DIR)/$(2) $(LOGO_BMP_TO_RAW)
	@$$(LOGO_MKDIR)
	@echo "Compiling_BMP_TO_RAW $$<"
	$$(LOGO_BMP_TO_RAW) $$@ $$<
endef
$(foreach LOGO_RAW_FILE,$(LOGO_RESOURCE_OBJ_LIST), \
  $(eval LOGO_BMP_FILE := $(patsubst %.raw,%.bmp,$(LOGO_RAW_FILE))) \
  $(eval $(call build-raw-file-from-bmp-file,$(LOGO_RAW_FILE),$(LOGO_BMP_FILE))) \
)

# KTE logo BMPs are often copied with old timestamps; always regenerate their raws.
LOGO_KTE_RAW_FILES := $(addprefix $(LOGO_BUILDDIR)/,$(filter %/kte_logo_switch/%,$(LOGO_RESOURCE_OBJ_LIST)))
$(LOGO_KTE_RAW_FILES): FORCE
FORCE:
.PHONY: FORCE
