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

아래 화면은 분할화면 커스텀과 ccNC 테마 하단바를 함께 표시한 웹 시뮬레이션입니다. 지도 선택 장면에는 ccNC 테마가 표시하는 목적지 설정·위치 저장 등의 버튼이 보입니다.

![화이트와 블랙 테마의 미디어 위젯과 지도 선택 화면](docs/screens/preview.gif)

| 화면 | 화이트 | 블랙 |
| --- | --- | --- |
| 미디어 위젯 | ![화이트 미디어](docs/screens/white.png) | ![블랙 미디어](docs/screens/black.png) |
| 지도 선택 버튼 | ![화이트 지도 선택](docs/screens/white-map.png) | ![블랙 지도 선택](docs/screens/black-map.png) |

지도와 지명은 가상으로 구성했습니다. 시계와 통화는 화면 예시이며, 택시미터기는 별도 앱의 실차 위젯 캡처입니다.

![시계](docs/screens/clock.png)

| 택시미터기 | 통화 중 예시 |
| --- | --- |
| ![운행 화면](docs/screens/taximeter.png) | ![가상 연락처](docs/screens/call.png) |
