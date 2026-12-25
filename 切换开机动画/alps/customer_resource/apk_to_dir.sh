#! /bin/bash
CUST_OUT=$1
TARGETOUT=$2
ABIS=$3
BUILD_GMS=$5
AAPT_TOOL=$6
ARCH_ABIS=${ABIS//","/" "}
APKS=`find ${CUST_OUT} -type f -name \*.apk`
strOperator="vendor/operator/app"
fileapp="fileapp"
strdata="data/app"

for apk_ in $APKS
do
	dirPath=$(dirname ${apk_})
	apkName=$(basename ${apk_})
	apkPrefix=${apk_%.*}
	target_out=$TARGETOUT${apkPrefix#*${CUST_OUT}}

	if [[ "$BUILD_GMS" == "yes" ]]; then
		apkPackage=$("$AAPT_TOOL" dump badging "$apk_" 2>/dev/null | awk -F"'" '/^package: name=/{print $2; exit}')
		if [[ "$apkPackage" == "com.huawei.appmarket" ]]; then
			rm -rf "$target_out"
			continue
		fi
	fi

    if [[ $dirPath =~ $strOperator ]]; then
  	  oa_out=$TARGETOUT${dirPath#*${CUST_OUT}}
	  mkdir -p $oa_out
      cp $apk_ $oa_out  > /dev/null 2>&1
      continue;
    fi

	if [[ $dirPath =~ $fileapp ]]; then
	  fa_out=$TARGETOUT${dirPath#*${CUST_OUT}}
	  mkdir -p $fa_out
      cp $apk_ $fa_out  > /dev/null 2>&1
      continue;
    fi

	rm -rf $target_out
	mkdir -p $target_out

	unzip -qo $apk_ -d $target_out
	mv $target_out/lib $target_out/../.lib > /dev/null 2>&1
	rm -rf $target_out/*   > /dev/null 2>&1
	mv $target_out/../.lib $target_out/lib   > /dev/null 2>&1
        cp -prf $apk_ $target_out  > /dev/null 2>&1
	for abi in $ARCH_ABIS
	do
		if [ -d $target_out/lib/$abi ]; then
			mv $target_out/lib/$abi ../.$abi
			rm -rf $target_out/lib/*
			mv ../.$abi $target_out/lib/$abi
			if [ $abi == "arm64-v8a" ]; then
				mv $target_out/lib/$abi $target_out/lib/arm64
			else
				mv $target_out/lib/$abi $target_out/lib/arm
			fi
			break
		fi
	done

done

