#!/system/bin/sh
# SPDX-FileCopyrightText: 2026
# AB OTA postinstall: write boot logo into non-A/B logo partition (shipped devices).
# New product is mounted at /postinstall when this runs.

LOGO_IMG=/postinstall/etc/ota_logo.bin
LOGO_DEV=/dev/block/by-name/logo

if [ ! -f "${LOGO_IMG}" ]; then
  echo "update_boot_logo: ${LOGO_IMG} missing, skip"
  exit 0
fi

if [ ! -e "${LOGO_DEV}" ]; then
  echo "update_boot_logo: ${LOGO_DEV} missing, skip"
  exit 0
fi

if dd if="${LOGO_IMG}" of="${LOGO_DEV}" bs=4096 conv=fsync; then
  echo "update_boot_logo: wrote ${LOGO_IMG} -> ${LOGO_DEV}"
  exit 0
fi

echo "update_boot_logo: dd failed"
exit 1
