# 모닝브리퍼

[모닝 브리핑](https://chipchips95.github.io/-morning-briefing/) 사이트를 띄우는 안드로이드 앱입니다.

## 기능

- 상단바 없는 전체 화면. 오른쪽 위 버튼으로 라이트/다크 전환(기본 라이트, 선택은 기억)
- 당겨서 새로고침 (상세 패널이 열려 있을 땐 동작하지 않음)
- 뒤로가기: 열린 상세 패널을 먼저 닫고, 그다음 앱 종료
- 오프라인이면 "인터넷 연결을 확인해 주세요" 화면과 다시 시도 버튼
- 사이트 하위 경로만 앱 안에서 열고, 기사 출처 같은 외부 링크는 기본 브라우저로 열기
- 새 브리핑 푸시 알림(Firebase): 사이트 저장소에 새 브리핑이 올라오면 GitHub Actions가 FCM 토픽 `daily-briefing`으로 알림을 보냄. 알림 본문은 그날 한줄평이고, 누르면 그날 브리핑이 바로 열림

## 설치

1. [Actions](../../actions) → 가장 최근 성공한 실행 → Artifacts의 `morning-briefer-debug-N` 다운로드
2. 압축을 풀고 APK를 폰으로 옮겨 설치 ("출처를 알 수 없는 앱 설치" 허용 필요)
3. 처음 실행할 때 알림 권한을 허용하면 아침 브리핑 알림을 받습니다

`DEBUG_KEYSTORE_BASE64` Secret에 고정 디버그 키가 들어 있어, 새 APK를 지우지 않고 덮어 설치할 수 있습니다.

## Firebase

`app/google-services.json`(Firebase 콘솔의 Android 앱 설정 파일)이 있어야 빌드됩니다. 알림 발송은 사이트 저장소 `chipchips95/-morning-briefing`의 `.github/workflows/notify.yml`이 맡고, 그 저장소의 `FIREBASE_SERVICE_ACCOUNT` Secret을 씁니다.

## 빌드

`main`에 push하면 GitHub Actions가 debug APK를 빌드합니다. Gradle wrapper 없이 `gradle/actions/setup-gradle`로 Gradle 8.11.1을 받아 씁니다. 로컬에서는 Gradle 8.11.1 이상과 JDK 17로 `gradle assembleDebug`를 실행하면 됩니다.
