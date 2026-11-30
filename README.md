# 분할화면 커스텀 1.0.2

순정 오른쪽 분할화면을 열면 선택한 외부 앱의 위젯을 표시합니다. 앱에서 기능을 켜고 설치된 위젯을 선택할 수 있습니다. 외부 앱 연동 방법은 [위젯 SDK 및 개발 안내](widget-sdk/README.md)를 참고하세요.

기본 미디어·시계 위젯과 전화 수신 화면을 제공하며, 설정에서 사용할 위젯과 순서를 정할 수 있습니다. 미디어 위젯은 차량의 화이트·블랙 모드에 맞춰 소스, 앨범 표지와 재생 정보를 표시합니다.

- [NEMESIS USB 설치 ZIP](custom-split-main-1.0.2-nemesis.zip)
- [NEMESIS 패키지 ZIP](custom-split-main-1.0.2-nemesis-package.zip)
- [파일 무결성 SHA-256](SHA256SUMS)

HMG-API 1.0.2 이상이 필요합니다. USB 설치 ZIP은 압축을 풀어 USB의 최상위에 복사합니다. 다른 설치 패키지와 `NEMESIS.data`를 덮어쓰지 않도록 각각 따로 설치하세요. 앱을 설치한 후 차량 앱 목록에서 **분할화면 커스텀**을 열어 설정하세요.

아이오닉 5의 Gen5W Android 4.4 및 기존 테마 환경에서 순정 손잡이, 패널 닫기와 주차 카메라 버튼 동작을 확인했습니다. 다른 차종과 후진 카메라 진입, 테마 미설치 환경 및 장시간 사용은 확인하지 못했습니다. NEMESIS USB 설치 경로는 패키지 구조만 확인했으며 차량에서 직접 설치하지 않았습니다.

`app`, `hook`, `sdk`, `src`, `examples`, `tests`는 해당 버전의 소스입니다. 빌드에는 Android SDK와 HMG-API 소스, 별도로 보관한 서명 키가 필요합니다.

## 화면 미리보기

같은 시뮬레이션에서 화이트·블랙 모드로 캡처했습니다. 도로와 지명, 통화 상대는 가상입니다. 일반 위젯 세 개를 넘길 때만 위치 점이 표시됩니다. 전화가 들어오면 통화 화면으로 전환됩니다.

![화면 전환](docs/screens/preview.gif)

| 화면 | 화이트 | 블랙 |
| --- | --- | --- |
| 시계 | ![화이트](docs/screens/white-clock.png) | ![블랙](docs/screens/black-clock.png) |
| 택시미터기 · 별도 앱 | ![화이트](docs/screens/white-taxi.png) | ![블랙](docs/screens/black-taxi.png) |
| 미디어 | ![화이트](docs/screens/white.png) | ![블랙](docs/screens/black.png) |
| 통화 중 · 가상 연락처 | ![화이트](docs/screens/white-phone.png) | ![블랙](docs/screens/black-phone.png) |
| 지도 선택 · ccNC 테마 연동 | ![화이트](docs/screens/white-map.png) | ![블랙](docs/screens/black-map.png) |
