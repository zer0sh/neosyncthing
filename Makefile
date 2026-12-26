# ==============================================================================
# Makefile para Syncthing Android (Modern Native Client)
# Automatizacion de entorno, compilacion multi-ABI y generacion de APKs y AAB
# ==============================================================================

SHELL := /bin/bash
.DEFAULT_GOAL := help

# Directorios principales
ROOT_DIR     := $(shell pwd)
ANDROID_DIR  := $(ROOT_DIR)/android
SCRIPTS_DIR  := $(ROOT_DIR)/scripts
JNILIBS_DIR  := $(ANDROID_DIR)/app/src/main/jniLibs
CORE_DIR     := $(ROOT_DIR)/syncthing-core
NDK_DIR      := $(ROOT_DIR)/ndk

# Salidas de compilacion
BUILDS_DIR      := $(ROOT_DIR)/builds
DEBUG_APK_DIR   := $(ANDROID_DIR)/app/build/outputs/apk/fdroid/debug
RELEASE_APK_DIR := $(ANDROID_DIR)/app/build/outputs/apk/play/release
FDROID_APK_DIR  := $(ANDROID_DIR)/app/build/outputs/apk/fdroid/release
DEBUG_APK       := $(shell ls -t $(BUILDS_DIR)/NeoSyncthing-*Debug-*.apk $(DEBUG_APK_DIR)/NeoSyncthing-*.apk 2>/dev/null | head -n 1)
RELEASE_APK     := $(shell ls -t $(BUILDS_DIR)/NeoSyncthing-playRelease-*.apk $(RELEASE_APK_DIR)/NeoSyncthing-*.apk 2>/dev/null | head -n 1)
RELEASE_AAB     := $(ANDROID_DIR)/app/build/outputs/bundle/playRelease/app-play-release.aab

# Identificadores de aplicacion
APP_ID       := net.neosyncthing.android
DEBUG_APP_ID := net.neosyncthing.android.debug
MAIN_ACT     := net.syncthing.android.ui.MainActivity

# Formato y colores en terminal
BOLD  := \033[1m
GREEN := \033[32m
CYAN  := \033[36m
YELLOW:= \033[33m
RED   := \033[31m
RESET := \033[0m

# ==============================================================================
# AYUDA Y DOCUMENTACION
# ==============================================================================
.PHONY: help
help:
	@echo -e "$(BOLD)$(CYAN)Syncthing Android - Automatizacion del Proyecto$(RESET)"
	@echo -e "Uso: $(BOLD)make [comando]$(RESET)\n"
	@echo -e "$(BOLD)Comandos de Entorno y Preparacion:$(RESET)"
	@echo -e "  $(GREEN)deps$(RESET)          Descarga y compila dependencias y binarios nativos locales"
	@echo -e "  $(GREEN)setup$(RESET)         Verifica dependencias del sistema y prepara permisos"
	@echo -e "  $(GREEN)build-native$(RESET)  Compila el nucleo Go multi-ABI (arm64, armv7, x86_64, x86)"
	@echo -e "  $(GREEN)status$(RESET)        Muestra el estado de herramientas y binarios generados\n"
	@echo -e "$(BOLD)Comandos de Generacion de Paquetes (APK / AAB):$(RESET)"
	@echo -e "  $(GREEN)apk$(RESET)           Compila el APK de depuracion (alias de apk-debug)"
	@echo -e "  $(GREEN)apk-debug$(RESET)     Compila el APK Debug (flavor fdroid) con soporte completo de ABIs"
	@echo -e "  $(GREEN)apk-release$(RESET)   Compila el APK Release (flavor play, firmado)"
	@echo -e "  $(GREEN)apk-fdroid$(RESET)    Compila el APK Release (flavor fdroid)"
	@echo -e "  $(GREEN)bundle$(RESET)        Genera el Android App Bundle (.aab) para Google Play"
	@echo -e "  $(GREEN)aab$(RESET)           Alias de bundle\n"
	@echo -e "$(BOLD)Comandos de Ejecucion y Pruebas en Dispositivo:$(RESET)"
	@echo -e "  $(GREEN)install$(RESET)       Instala el APK Debug en el dispositivo o emulador conectado"
	@echo -e "  $(GREEN)run$(RESET)           Instala y abre la app en el dispositivo conectado"
	@echo -e "  $(GREEN)logs$(RESET)          Muestra el registro filtrado de logcat en vivo"
	@echo -e "  $(GREEN)test$(RESET)          Ejecuta las pruebas unitarias con Gradle"
	@echo -e "  $(GREEN)lint$(RESET)          Ejecuta analisis estatico con Android Lint\n"
	@echo -e "$(BOLD)Comandos de Limpieza:$(RESET)"
	@echo -e "  $(GREEN)clean$(RESET)         Limpia artefactos generados por Gradle"
	@echo -e "  $(GREEN)clean-all$(RESET)     Limpia Gradle, cache temporal y binarios jniLibs"

# ==============================================================================
# CONFIGURACION Y PREPARACION
# ==============================================================================
.PHONY: deps dependencies
deps: setup build-native
dependencies: deps

.PHONY: setup
setup:
	@echo -e "$(CYAN)--> Verificando dependencias del sistema...$(RESET)"
	@which go >/dev/null 2>&1 || (echo -e "$(RED)Error: Go no esta instalado. Instalar con sudo apt install golang-go$(RESET)" && exit 1)
	@which java >/dev/null 2>&1 || (echo -e "$(RED)Error: Java JDK no esta instalado.$(RESET)" && exit 1)
	@echo -e "  [x] Compilador Go: $$(go version)"
	@echo -e "  [x] Runtime Java: $$(java -version 2>&1 | head -n 1)"
	@chmod +x $(SCRIPTS_DIR)/*.sh
	@chmod +x $(ANDROID_DIR)/gradlew
	@if [ ! -f "$(ANDROID_DIR)/local.properties" ]; then \
		if [ -d "$$HOME/Android/Sdk" ]; then \
			echo "sdk.dir=$$HOME/Android/Sdk" > $(ANDROID_DIR)/local.properties; \
			echo -e "  [x] Configurado local.properties con SDK en $$HOME/Android/Sdk"; \
		elif [ -d "$$HOME/Dev/Android" ]; then \
			echo "sdk.dir=$$HOME/Dev/Android" > $(ANDROID_DIR)/local.properties; \
			echo -e "  [x] Configurado local.properties con SDK en $$HOME/Dev/Android"; \
		fi \
	fi
	@$(SCRIPTS_DIR)/accept-licenses.sh
	@echo -e "$(GREEN)--> Entorno configurado correctamente.$(RESET)"

# ==============================================================================
# COMPILACION DE BINARIOS NATIVOS (MULTI-ABI)
# ==============================================================================
.PHONY: build-native
build-native: setup
	@echo -e "$(CYAN)--> Iniciando compilacion de binarios nativos para Android...$(RESET)"
	@$(SCRIPTS_DIR)/build-native.sh
	@echo -e "$(GREEN)--> Binarios nativos generados exitosamente en $(JNILIBS_DIR)$(RESET)"

# Verificacion interna de presencia de binarios nativos
.PHONY: check-native
check-native: setup
	@if [ ! -f "$(JNILIBS_DIR)/arm64-v8a/libsyncthingnative.so" ] || \
	    [ ! -f "$(JNILIBS_DIR)/armeabi-v7a/libsyncthingnative.so" ]; then \
		echo -e "$(YELLOW)Aviso: Binarios nativos no encontrados en jniLibs. Compilando automaticamente...$(RESET)"; \
		$(MAKE) build-native; \
	fi

# ==============================================================================
# GENERACION DE APKS Y BUNDLES
# ==============================================================================
.PHONY: apk apk-debug
apk: apk-debug

apk-debug: check-native
	@echo -e "$(CYAN)--> Generando APK de depuracion (Debug)...$(RESET)"
	@cd $(ANDROID_DIR) && ./gradlew assembleFdroidDebug
	@mkdir -p $(BUILDS_DIR)
	@LATEST_APK=$$(ls -t $(DEBUG_APK_DIR)/NeoSyncthing-*.apk 2>/dev/null | head -n 1); \
	if [ -n "$$LATEST_APK" ] && [ -f "$$LATEST_APK" ]; then \
		cp -f "$$LATEST_APK" $(BUILDS_DIR)/; \
		echo -e "$(GREEN)--> APK Debug generado en $(BUILDS_DIR)/:$(RESET)"; \
		ls -lh "$(BUILDS_DIR)/$$(basename $$LATEST_APK)"; \
	else \
		echo -e "$(RED)Error: No se genero el APK esperado.$(RESET)" && exit 1; \
	fi

.PHONY: apk-release
apk-release: check-native
	@echo -e "$(CYAN)--> Generando APK Release (Play)...$(RESET)"
	@cd $(ANDROID_DIR) && ./gradlew assemblePlayRelease
	@mkdir -p $(BUILDS_DIR)
	@LATEST_APK=$$(ls -t $(RELEASE_APK_DIR)/NeoSyncthing-*.apk 2>/dev/null | head -n 1); \
	if [ -n "$$LATEST_APK" ] && [ -f "$$LATEST_APK" ]; then \
		cp -f "$$LATEST_APK" $(BUILDS_DIR)/; \
		echo -e "$(GREEN)--> APK Release generado en $(BUILDS_DIR)/:$(RESET)"; \
		ls -lh "$(BUILDS_DIR)/$$(basename $$LATEST_APK)"; \
	else \
		echo -e "$(GREEN)--> APKs Release generados en $(RELEASE_APK_DIR)/$(RESET)"; \
	fi

.PHONY: apk-fdroid
apk-fdroid: check-native
	@echo -e "$(CYAN)--> Generando APK Release (F-Droid)...$(RESET)"
	@cd $(ANDROID_DIR) && ./gradlew assembleFdroidRelease
	@mkdir -p $(BUILDS_DIR)
	@LATEST_APK=$$(ls -t $(FDROID_APK_DIR)/NeoSyncthing-*.apk 2>/dev/null | head -n 1); \
	if [ -n "$$LATEST_APK" ] && [ -f "$$LATEST_APK" ]; then \
		cp -f "$$LATEST_APK" $(BUILDS_DIR)/; \
		echo -e "$(GREEN)--> APK F-Droid generado en $(BUILDS_DIR)/:$(RESET)"; \
		ls -lh "$(BUILDS_DIR)/$$(basename $$LATEST_APK)"; \
	else \
		echo -e "$(GREEN)--> APKs F-Droid generados en $(FDROID_APK_DIR)/$(RESET)"; \
	fi

.PHONY: bundle aab
bundle: check-native
	@echo -e "$(CYAN)--> Generando Android App Bundle (.aab) para Google Play...$(RESET)"
	@cd $(ANDROID_DIR) && ./gradlew bundlePlayRelease
	@mkdir -p $(BUILDS_DIR)
	@if [ -f "$(RELEASE_AAB)" ]; then \
		cp -f "$(RELEASE_AAB)" $(BUILDS_DIR)/NeoSyncthing-playRelease.aab; \
		echo -e "$(GREEN)--> Bundle Release generado exitosamente:$(RESET)"; \
		ls -lh $(BUILDS_DIR)/NeoSyncthing-playRelease.aab; \
	else \
		echo -e "$(RED)Error: No se genero el Bundle esperado.$(RESET)" && exit 1; \
	fi

aab: bundle

# ==============================================================================
# DESPLIEGUE Y PRUEBAS EN DISPOSITIVO (ADB)
# ==============================================================================
.PHONY: install
install: apk-debug
	@echo -e "$(CYAN)--> Instalando APK en dispositivo conectado via ADB...$(RESET)"
	@which adb >/dev/null 2>&1 || (echo -e "$(RED)Error: adb no encontrado en PATH$(RESET)" && exit 1)
	@TARGET_APK=$$(ls -t $(BUILDS_DIR)/NeoSyncthing-*Debug-*.apk $(DEBUG_APK_DIR)/NeoSyncthing-*.apk 2>/dev/null | head -n 1); \
	if [ -z "$$TARGET_APK" ]; then echo -e "$(RED)Error: No se encontro APK Debug.$(RESET)" && exit 1; fi; \
	echo -e "$(CYAN)--> Instalando: $$TARGET_APK$(RESET)"; \
	adb install -r "$$TARGET_APK"
	@echo -e "$(GREEN)--> Aplicacion instalada con exito.$(RESET)"

.PHONY: run
run: install
	@echo -e "$(CYAN)--> Iniciando $(DEBUG_APP_ID) en dispositivo...$(RESET)"
	@adb shell am start -n $(DEBUG_APP_ID)/$(MAIN_ACT)
	@echo -e "$(GREEN)--> Actividad iniciada.$(RESET)"

.PHONY: logs
logs:
	@echo -e "$(CYAN)--> Conectando a logs de Syncthing (Ctrl+C para salir)...$(RESET)"
	@adb logcat -v time | grep -E "(Syncthing|SyncthingService|SyncthingRunner|SyncthingApp)"

# ==============================================================================
# CALIDAD Y PRUEBAS
# ==============================================================================
.PHONY: test
test:
	@echo -e "$(CYAN)--> Ejecutando pruebas unitarias...$(RESET)"
	@cd $(ANDROID_DIR) && ./gradlew test

.PHONY: lint
lint:
	@echo -e "$(CYAN)--> Ejecutando analisis estatico de codigo (Lint)...$(RESET)"
	@cd $(ANDROID_DIR) && ./gradlew lintFdroidDebug

# ==============================================================================
# LIMPIEZA
# ==============================================================================
.PHONY: clean
clean:
	@echo -e "$(CYAN)--> Limpiando compilaciones de Gradle...$(RESET)"
	@cd $(ANDROID_DIR) && ./gradlew clean
	@rm -rf $(ANDROID_DIR)/app/build $(ANDROID_DIR)/.gradle
	@echo -e "$(GREEN)--> Limpieza completada.$(RESET)"

.PHONY: clean-all
clean-all: clean
	@echo -e "$(CYAN)--> Limpiando binarios nativos y artefactos temporales...$(RESET)"
	@rm -rf $(JNILIBS_DIR)/* $(BUILDS_DIR)
	@rm -f $(CORE_DIR)/syncthing $(CORE_DIR)/build-tool
	@echo -e "$(GREEN)--> Limpieza total completada.$(RESET)"

# ==============================================================================
# ESTADO DEL PROYECTO
# ==============================================================================
.PHONY: status
status:
	@echo -e "$(BOLD)$(CYAN)=== Estado del Proyecto Syncthing Android ===$(RESET)"
	@echo -e "Java:     $$(java -version 2>&1 | head -n 1)"
	@echo -e "Go:       $$(go version 2>/dev/null || echo 'No instalado')"
	@echo -e "NDK:      $$(ls -d $(NDK_DIR)/android-ndk-* 2>/dev/null || echo 'No encontrado en ndk/')"
	@echo -e "\n$(BOLD)Binarios Nativos (jniLibs):$(RESET)"
	@if [ -d "$(JNILIBS_DIR)" ]; then \
		for abi in arm64-v8a armeabi-v7a x86_64 x86; do \
			if [ -f "$(JNILIBS_DIR)/$$abi/libsyncthingnative.so" ]; then \
				size=$$(ls -lh $(JNILIBS_DIR)/$$abi/libsyncthingnative.so | awk '{print $$5}'); \
				echo -e "  [x] $$abi: libsyncthingnative.so ($$size)"; \
			else \
				echo -e "  [ ] $$abi: No compilado"; \
			fi \
		done \
	else \
		echo -e "  [ ] Directorio jniLibs no encontrado"; \
	fi
	@echo -e "\n$(BOLD)Paquetes Generados:$(RESET)"
	@if [ -f "$(DEBUG_APK)" ]; then \
		echo -e "  Debug APK:   $$(ls -lh $(DEBUG_APK) | awk '{print $$5}') -> $(DEBUG_APK)"; \
	else \
		echo -e "  Debug APK:   No generado (ejecutar 'make apk')"; \
	fi
	@if [ -f "$(RELEASE_AAB)" ]; then \
		echo -e "  Release AAB: $$(ls -lh $(RELEASE_AAB) | awk '{print $$5}') -> $(RELEASE_AAB)"; \
	else \
		echo -e "  Release AAB: No generado (ejecutar 'make bundle')"; \
	fi
