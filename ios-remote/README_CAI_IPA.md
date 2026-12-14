# CarPlay Xe — App iPhone (`.ipa`) dùng Offline với đầu xe Android

App iOS thuần viết bằng **SwiftUI** (`ios-remote/`) thay thế hoàn toàn giao diện trình duyệt web Safari, hoạt động **không cần Internet / 4G**:

- Có sẵn **1.837 địa danh Việt Nam offline** (`offline_vn_places.tsv`), tìm đường & lưu **Nhà riêng / Cơ quan / Điểm qua** ngay trên iPhone.
- **Tự động dò đầu xe** qua Bonjour mDNS (`_carplay._tcp.`) và dải IP nội bộ (`192.168.43.1`, `192.168.49.1`, `172.20.10.x`...).
- Duyệt & phát **Nhạc / Video offline lưu trên đầu xe & USB** (`/api/local/list`, `/api/local/play`).

## Cách kết nối trên xe KHÔNG cần mạng Internet / 4G
1. Trên **đầu xe Android**: bật **Điểm phát Wi-Fi (Hotspot)** *(chỉ phát Wi-Fi nội bộ giữa đầu xe và iPhone, không cần SIM/mạng)*.
2. Trên **iPhone**: kết nối vào Wi-Fi của đầu xe *(hoặc bật Điểm truy cập cá nhân trên iPhone để đầu xe bắt vào)*.
3. Mở app **CarPlay Xe** trên iPhone — app tự dò ra đầu xe trong 1–2 giây.

## Cách đóng gói thành file `.ipa` từ Windows (miễn phí qua GitHub macOS)
Vì máy Windows không chạy được Xcode, thư mục đã kèm sẵn workflow `.github/workflows/build-ipa.yml`:

1. Đẩy thư mục dự án lên một repository GitHub (Public hoặc Private đều được).
2. Vào tab **Actions** trên GitHub → chọn **Build iOS CarPlayRemote IPA** → bấm **Run workflow**.
3. Sau ~2 phút, tải gói artifact **`CarPlayRemote-ios-ipa`** chứa file **`CarPlayRemote.ipa`**.
4. Mở **Sideloadly** hoặc **AltStore** trên Windows, cắm cáp USB vào iPhone, chọn file `CarPlayRemote.ipa` và đăng nhập Apple ID để cài thẳng lên iPhone.
   *(Hoặc nếu có máy Mac chạy Xcode, mở trực tiếp `ios-remote/CarPlayRemote.xcodeproj`, cắm iPhone và bấm Run).*
