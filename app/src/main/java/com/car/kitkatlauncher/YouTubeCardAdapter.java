package com.car.kitkatlauncher;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * YouTube-authentic 16:9 thumbnail grid adapter supporting video cards, channel cards,
 * local offline media cards, quick favorite heart toggles, and direct channel navigation.
 */
public final class YouTubeCardAdapter extends BaseAdapter {

    public static final String CHANNEL_CARD_PREFIX = "CHANNEL_CARD|";

    public interface Listener {
        void onCardClicked(YouTubeResolver.SearchItem item, int position);
        void onFavoriteToggled(YouTubeResolver.SearchItem item);
        void onOpenChannel(YouTubeResolver.SearchItem item);
        void onMoreActions(YouTubeResolver.SearchItem item, int position);
        boolean isFavorite(String videoId);
        String getActiveVideoId();
        void bindThumbnail(String videoId, ImageView targetImg);
    }

    private final Context context;
    private final List<YouTubeResolver.SearchItem> items;
    private final Listener listener;
    private final Drawable heartOutlineIcon;
    private final Drawable heartFilledIcon;
    private final Drawable localAudioBadge;
    private final Drawable localVideoBadge;
    private final Drawable searchBadge;
    private final Map<String, Drawable> avatarCache = new HashMap<>();

    public YouTubeCardAdapter(Context context, List<YouTubeResolver.SearchItem> items, Listener listener) {
        this.context = context;
        this.items = items;
        this.listener = listener;
        this.heartOutlineIcon = CarPlayIcons.createGlyph(context, CarPlayIcons.GLYPH_YT_HEART_OUTLINE, 16, 0xFFFFFFFF);
        this.heartFilledIcon = CarPlayIcons.createGlyph(context, CarPlayIcons.GLYPH_YT_HEART_FILLED, 16, 0xFFFF2D55);
        this.localAudioBadge = CarPlayIcons.createSquircleIcon(context, CarPlayIcons.ICON_LOCAL_MEDIA, 42);
        this.localVideoBadge = CarPlayIcons.createYouTubeLogoBadge(context, 44, 30);
        this.searchBadge = CarPlayIcons.createGlyph(context, CarPlayIcons.GLYPH_SEARCH, 28, 0xFFFF5269);
    }

    @Override
    public int getCount() {
        return items != null ? items.size() : 0;
    }

    @Override
    public YouTubeResolver.SearchItem getItem(int position) {
        if (items == null || position < 0 || position >= items.size()) return null;
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(final int position, View convertView, ViewGroup parent) {
        View card = convertView;
        if (card == null) {
            card = LayoutInflater.from(context).inflate(R.layout.item_youtube_card, parent, false);
        }
        final YouTubeResolver.SearchItem item = getItem(position);
        if (item == null) return card;

        ImageView imgThumb = card.findViewById(R.id.imgYtCardThumb);
        View layoutFallback = card.findViewById(R.id.layoutYtCardFallback);
        ImageView imgFallbackIcon = card.findViewById(R.id.imgYtCardFallbackIcon);
        TextView txtFallbackLabel = card.findViewById(R.id.txtYtCardFallbackLabel);
        ImageView btnFav = card.findViewById(R.id.btnYtCardFav);
        TextView btnMore = card.findViewById(R.id.btnYtCardMore);
        TextView txtDuration = card.findViewById(R.id.txtYtCardDuration);
        ImageView imgAvatar = card.findViewById(R.id.imgYtCardAvatar);
        TextView txtTitle = card.findViewById(R.id.txtYtCardTitle);
        TextView txtSub = card.findViewById(R.id.txtYtCardSub);

        String pub = item.publishedText != null ? item.publishedText : "";
        boolean isChannelCard = pub.startsWith(CHANNEL_CARD_PREFIX);
        boolean isFollowedChannel = pub.contains("|followed");
        boolean isOfflineVideo = pub.startsWith("VIDEO");
        boolean isOfflineAudio = pub.startsWith("NHẠC");
        String vid = YouTubeResolver.extractVideoId(item.videoId);
        boolean isKeywordRow = !isChannelCard && !isOfflineVideo && !isOfflineAudio && (vid == null || vid.isEmpty());

        String activeVid = listener != null ? YouTubeResolver.extractVideoId(listener.getActiveVideoId()) : null;
        boolean isNowPlaying = !isChannelCard && vid != null && vid.equals(activeVid);

        if (vid != null && !isOfflineVideo && !isOfflineAudio && !isKeywordRow && listener != null) {
            layoutFallback.setVisibility(View.GONE);
            imgThumb.setVisibility(View.VISIBLE);
            imgThumb.setTag(vid);
            listener.bindThumbnail(vid, imgThumb);
        } else {
            imgThumb.setTag(null);
            imgThumb.setImageDrawable(null);
            imgThumb.setVisibility(View.GONE);
            layoutFallback.setVisibility(View.VISIBLE);
            if (isChannelCard) {
                imgFallbackIcon.setImageDrawable(getCachedAvatar(item.author));
                txtFallbackLabel.setText(isFollowedChannel ? "Kênh đã theo dõi" : "Mở kênh YouTube");
            } else if (isOfflineAudio) {
                imgFallbackIcon.setImageDrawable(localAudioBadge);
                txtFallbackLabel.setText("Nhạc trên xe");
            } else if (isOfflineVideo) {
                imgFallbackIcon.setImageDrawable(localVideoBadge);
                txtFallbackLabel.setText("Video trên xe");
            } else {
                imgFallbackIcon.setImageDrawable(searchBadge);
                txtFallbackLabel.setText("Tìm & phát");
            }
        }

        boolean canFav = !isChannelCard && !isOfflineVideo && !isOfflineAudio && !isKeywordRow;
        if (canFav) {
            btnFav.setVisibility(View.VISIBLE);
            boolean fav = listener != null && listener.isFavorite(vid);
            btnFav.setImageDrawable(fav ? heartFilledIcon : heartOutlineIcon);
            btnFav.setOnClickListener(v -> {
                if (listener != null) listener.onFavoriteToggled(item);
            });
        } else {
            btnFav.setVisibility(View.GONE);
            btnFav.setOnClickListener(null);
        }

        if (!isKeywordRow && !isOfflineVideo && !isOfflineAudio) {
            btnMore.setVisibility(View.VISIBLE);
            btnMore.setOnClickListener(v -> {
                if (listener != null) listener.onMoreActions(item, position);
            });
        } else {
            btnMore.setVisibility(View.GONE);
            btnMore.setOnClickListener(null);
        }

        String badgeText;
        if (isNowPlaying) {
            badgeText = "♫ Đang phát";
        } else if (isChannelCard) {
            badgeText = isFollowedChannel ? "✓ Đã theo dõi" : "Mở kênh";
        } else if (item.durationText != null && !item.durationText.isEmpty()) {
            badgeText = item.durationText;
        } else if (isOfflineVideo) {
            badgeText = "Video xe";
        } else if (isOfflineAudio) {
            badgeText = "Nhạc xe";
        } else if (isKeywordRow) {
            badgeText = "Gợi ý";
        } else {
            badgeText = "YouTube";
        }
        txtDuration.setText(badgeText);
        txtDuration.setBackgroundResource(isNowPlaying ? R.drawable.bg_carplay_btn_pink : R.drawable.bg_yt_duration_badge);

        String channelLabel = YouTubeLibraryStore.sanitizeChannelName(item.author);
        if (channelLabel.isEmpty()) channelLabel = isChannelCard ? "Kênh YouTube" : (item.author != null ? item.author : "YouTube");
        imgAvatar.setImageDrawable(getCachedAvatar(channelLabel));

        txtTitle.setText(item.title);
        txtTitle.setTextColor(isNowPlaying ? 0xFFFF6B81 : 0xFFFFFFFF);

        StringBuilder sub = new StringBuilder(channelLabel);
        if (!isChannelCard && !pub.isEmpty()) {
            sub.append("  •  ").append(pub);
        } else if (isChannelCard) {
            sub.setLength(0);
            sub.append(isFollowedChannel ? "Đang theo dõi • Chạm để xem video" : "Kênh gần đây • Chạm để truy cập");
        }
        txtSub.setText(sub.toString());

        boolean canOpenChannel = !isOfflineVideo && !isOfflineAudio && !isKeywordRow
                && !YouTubeLibraryStore.sanitizeChannelName(item.author).isEmpty();
        if (canOpenChannel) {
            View.OnClickListener chClick = v -> {
                if (listener != null) listener.onOpenChannel(item);
            };
            imgAvatar.setOnClickListener(chClick);
            txtSub.setOnClickListener(chClick);
        } else {
            imgAvatar.setOnClickListener(null);
            txtSub.setOnClickListener(null);
        }

        card.setOnClickListener(v -> {
            if (listener != null) listener.onCardClicked(item, position);
        });
        return card;
    }

    private Drawable getCachedAvatar(String author) {
        String key = author != null ? author.trim() : "YT";
        Drawable cached = avatarCache.get(key);
        if (cached == null) {
            cached = CarPlayIcons.createChannelAvatarDrawable(context, key, 32);
            if (avatarCache.size() > 64) avatarCache.clear();
            avatarCache.put(key, cached);
        }
        return cached;
    }
}
