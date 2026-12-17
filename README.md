> **이 프로젝트는 [new-gen-theme-for-5w](https://github.com/neev-c5g/new-gen-theme-for-5w)로 통합되었습니다.**
> 분할화면 위젯은 이제 ccNC 테마와 하나의 모드(New Generation Theme)로 배포됩니다. 새 설치와 업데이트는 위 저장소의 [릴리스](https://github.com/neev-c5g/new-gen-theme-for-5w/releases/latest)를 이용해 주세요. 설치 전에 [웹 시뮬레이터](https://neev-c5g.github.io/new-gen-theme-for-5w/)에서 화면을 눌러 볼 수 있습니다. 이 저장소는 더 이상 업데이트하지 않습니다.

# 분할화면 커스텀 1.0.3

순정 오른쪽 분할화면을 열면 선택한 외부 앱의 위젯을 표시합니다. 앱에서 기능을 켜고 설치된 위젯을 선택할 수 있습니다. 외부 앱 연동 방법은 [위젯 SDK 및 개발 안내](widget-sdk/README.md)를 참고하세요.

기본 미디어·시계 위젯과 전화 수신 화면을 제공하며, 설정에서 사용할 위젯과 순서를 정할 수 있습니다. 미디어 위젯은 차량의 화이트·블랙 모드에 맞춰 소스, 앨범 표지와 재생 정보를 표시합니다.

## 네메시스 앱 개발자분께 · 분할화면 위젯 SDK

만드신 앱에서 지도를 보면서도 확인하고 싶은 값이나 자주 누르는 버튼이 있나요? **분할화면 위젯 SDK로 그 기능을 오른쪽 패널에 연결해 주세요.** 예를 들어 택시미터기는 전체 화면 앱에서 운행을 시작하면 위젯에서도 같은 운행의 요금과 거리를 보여줍니다. 위젯에서 앱을 열어 운행기록을 확인할 수도 있습니다.

시계 예제의 위젯 서비스를 내 앱에 추가하고, 시각을 표시하는 부분을 앱의 상태 값으로 바꿔 보세요. 패널 화면은 Android 4.4용 `RemoteViews`로 만들고, 버튼은 `PendingIntent`로 앱의 기존 기능에 연결할 수 있습니다. 연동한 앱을 설치하면 사용자가 분할화면 커스텀 설정에서 위젯을 골라 원하는 순서에 놓을 수 있습니다.

[SDK 다운로드](https://github.com/neev-c5g/custom-split-widgets-5w/releases/download/v1.0.2/custom-split-widget-sdk-1.0.2.zip) · [개발 가이드](https://github.com/neev-c5g/custom-split-widgets-5w/tree/main/widget-sdk#시작하기) · [시계 예제 소스](https://github.com/neev-c5g/custom-split-widgets-5w/tree/main/widget-sdk/examples/clock)

**택시미터기는 별도 설치 앱입니다.** 설치한 뒤 분할화면 커스텀 설정에서 택시미터기 위젯을 활성화해 주세요. [택시미터기 다운로드 및 설치 안내](https://github.com/neev-c5g/taximeter-5w)

- [NEMESIS USB 설치 ZIP](custom-split-main-1.0.3-nemesis.zip)
- [NEMESIS 패키지 ZIP](custom-split-main-1.0.3-nemesis-package.zip)
- [파일 무결성 SHA-256](SHA256SUMS)

HMG-API 1.0.2 이상이 필요합니다. USB 설치 ZIP은 압축을 풀어 USB의 최상위에 복사합니다. 다른 설치 패키지와 `NEMESIS.data`를 덮어쓰지 않도록 각각 따로 설치하세요. 앱을 설치한 후 차량 앱 목록에서 **분할화면 커스텀**을 열어 설정하세요.

아이오닉 5의 Gen5W Android 4.4 및 기존 테마 환경에서 순정 손잡이, 패널 닫기와 주차 카메라 버튼 동작을 확인했습니다. 다른 차종과 후진 카메라 진입, 테마 미설치 환경 및 장시간 사용은 확인하지 못했습니다. NEMESIS USB 설치 경로는 패키지 구조만 확인했으며 차량에서 직접 설치하지 않았습니다.

`app`, `hook`, `sdk`, `src`, `examples`, `tests`는 해당 버전의 소스입니다. 빌드에는 Android SDK와 HMG-API 소스, 별도로 보관한 서명 키가 필요합니다.

## 화면 미리보기

아이오닉 5 Gen5W 화면을 기준으로 만든 시뮬레이션입니다. 패널 모음은 왼쪽부터 시계, 택시미터기(별도 앱), 미디어, 통화 중, 지도 선택 상태 순입니다. 지도 선택 버튼은 하단바에 있어 마지막 패널에는 미디어가 보입니다.

**화이트 테마 · 시계 전체 화면**

![화이트 테마 · 시계 전체 화면](docs/screens/v1.0.2/clock-white.png)

**블랙 테마 · 미디어 전체 화면**

![블랙 테마 · 미디어 전체 화면](docs/screens/v1.0.2/media-black.png)

**분할화면 패널 10장 · 위쪽 화이트, 아래쪽 블랙**

![분할화면 패널 10장 · 위쪽 화이트, 아래쪽 블랙](docs/screens/v1.0.2/panels-10.jpg)

## 1.0.3 열선 / 통풍

열선 / 통풍 연동 화면을 오른쪽 패널에 표시합니다. 아래는 시뮬레이션 화면입니다. SDK는 기존 1.0.2를 사용합니다.

![열선 / 통풍 분할창](docs/screens/climate-split.png)
