package com.github.markpairdha.whatsapp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Base64;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.squareup.picasso.Picasso;

import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.MessageViewHolder> {

    private List<Messages> userMessagesList;
    private FirebaseAuth mAuth;
    private DatabaseReference usersRef;

    public MessageAdapter(List<Messages> userMessagesList) {
        this.userMessagesList = userMessagesList;
    }

    public static class MessageViewHolder extends RecyclerView.ViewHolder {
        public TextView senderMessageText, receiverMessageText;
        public CircleImageView receiverProfileImage;
        public ImageView messageSenderPicture, messageReceiverPicture;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            senderMessageText = itemView.findViewById(R.id.sender_message_text);
            receiverMessageText = itemView.findViewById(R.id.receiver_message_text);
            receiverProfileImage = itemView.findViewById(R.id.message_profile_image);
            messageReceiverPicture = itemView.findViewById(R.id.message_receiver_image_view);
            messageSenderPicture = itemView.findViewById(R.id.message_sender_image_view);
        }
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup viewGroup, int i) {
        View view = LayoutInflater.from(viewGroup.getContext())
                .inflate(R.layout.custom_messages_layout, viewGroup, false);
        mAuth = FirebaseAuth.getInstance();
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull final MessageViewHolder holder, int position) {
        final Context ctx = holder.itemView.getContext();
        final String messageSenderId = (mAuth.getCurrentUser() != null) ? mAuth.getCurrentUser().getUid() : "";
        final Messages messages = userMessagesList.get(position);

        String fromUserID = messages.getFrom();
        String fromMessageType = messages.getType();
        if (fromUserID == null || fromMessageType == null) return;

        usersRef = FirebaseDatabase.getInstance().getReference().child("Users").child(fromUserID);
        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.hasChild("image")) {
                    String receiverImage = dataSnapshot.child("image").getValue(String.class);
                    if (receiverImage != null && !receiverImage.isEmpty()) {
                        Picasso.get().load(receiverImage).placeholder(R.drawable.profile_image).into(holder.receiverProfileImage);
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError databaseError) {}
        });

        holder.receiverMessageText.setVisibility(View.GONE);
        holder.receiverProfileImage.setVisibility(View.GONE);
        holder.senderMessageText.setVisibility(View.GONE);
        holder.messageSenderPicture.setVisibility(View.GONE);
        holder.messageReceiverPicture.setVisibility(View.GONE);

        int sCol = ThemeManagerHelper.getSenderBubbleColor(ctx);
        int rCol = ThemeManagerHelper.getReceiverBubbleColor(ctx);
        int tCol = ThemeManagerHelper.getBubbleTextColor(ctx);

        if (fromMessageType.equals("image") || fromMessageType.equals("view_once")) {
            final boolean isMine = fromUserID.equals(messageSenderId);
            final ImageView targetImg = isMine ? holder.messageSenderPicture : holder.messageReceiverPicture;
            if (!isMine) holder.receiverProfileImage.setVisibility(View.VISIBLE);
            targetImg.setVisibility(View.VISIBLE);

            final String payload = ClientMediaEncryptor.unwrapAndDecryptMedia(messages.getMessage(), messages.getFrom(), messages.getTo());
            if (fromMessageType.equals("view_once") && !isMine) {
                targetImg.setImageResource(R.drawable.app_brand_logo);
                targetImg.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        showFullScreenPhoto(ctx, payload);
                        deleteMessageFromDb(messages, true);
                    }
                });
            } else {
                loadImageIntoView(payload, targetImg);
                targetImg.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { showFullScreenPhoto(ctx, payload); }
                });
            }
            targetImg.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    showLuxuryMessageSheet(ctx, holder, messages, "[Photo]", null, "", isMine);
                    return true;
                }
            });
        } else {
            final String plain = CryptoHelper.decrypt(messages.getMessage(), messages.getFrom(), messages.getTo());
            final String timeStr = messages.getTime() + " - " + messages.getDate();
            final boolean isMine = fromUserID.equals(messageSenderId);
            final TextView activeBubble = isMine ? holder.senderMessageText : holder.receiverMessageText;

            String shortTime = messages.getTime() != null ? messages.getTime() : "";
            android.text.SpannableString ss = new android.text.SpannableString(plain + "   " + shortTime);
            ss.setSpan(new android.text.style.RelativeSizeSpan(0.68f), plain.length() + 3, ss.length(), 0);
            ss.setSpan(new android.text.style.ForegroundColorSpan(isMine ? 0xE6FFFFFF : 0xFF8E8E93), plain.length() + 3, ss.length(), 0);

            if (!isMine) holder.receiverProfileImage.setVisibility(View.VISIBLE);
            activeBubble.setVisibility(View.VISIBLE);
            activeBubble.setBackgroundResource(isMine ? R.drawable.sender_messages_layout : R.drawable.receiver_messages_layout);
            activeBubble.setTextColor(isMine ? Color.WHITE : Color.BLACK);
            activeBubble.setText(ss);

            activeBubble.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    HapticHelper.tick(ctx);
                    showLuxuryMessageSheet(ctx, holder, messages, plain, activeBubble, timeStr, isMine);
                    return true;
                }
            });
        }
    }

    // Apple + Telegram Style Floating Reaction Capsule & Clean Action Sheet
    private void showLuxuryMessageSheet(final Context ctx, final MessageViewHolder holder, final Messages messages,
                                        final String plain, final TextView activeBubble, final String timeStr, final boolean isMine) {
        final BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFDF5);
        root.setPadding(28, 24, 28, 36);

        // 1. Floating Gold Emoji Reaction Capsule Row
        LinearLayout emojiCapsule = new LinearLayout(ctx);
        emojiCapsule.setOrientation(LinearLayout.HORIZONTAL);
        emojiCapsule.setGravity(Gravity.CENTER);
        emojiCapsule.setBackgroundResource(R.drawable.royal_setting_card);
        emojiCapsule.setPadding(16, 14, 16, 14);

        String[] emojis = {"❤️", "🔥", "👑", "😂", "👍", "😮", "🙏"};
        for (final String em : emojis) {
            TextView tv = new TextView(ctx);
            tv.setText(em);
            tv.setTextSize(24f);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(18, 8, 18, 8);
            tv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    HapticHelper.tick(ctx);
                    if (activeBubble != null) {
                        activeBubble.setText(plain + "   " + em + "\n\n" + timeStr);
                    }
                    sheet.dismiss();
                }
            });
            emojiCapsule.addView(tv);
        }
        root.addView(emojiCapsule);

        // 2. Action Buttons Row (Quote Reply | Delete for Me | Unsend for Everyone)
        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.VERTICAL);
        actions.setPadding(0, 20, 0, 0);

        TextView replyBtn = makeActionRow(ctx, "↩️   Quote & Reply to Message", 0xFF1A1200);
        replyBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sheet.dismiss();
                if (ctx instanceof Activity) {
                    EditText inp = ((Activity) ctx).findViewById(R.id.input_message);
                    if (inp != null) {
                        String sq = plain.length() > 26 ? plain.substring(0, 26) + "..." : plain;
                        inp.setText("↩️ [" + sq + "]\n➔ ");
                        inp.setSelection(inp.getText().length());
                    }
                }
            }
        });
        actions.addView(replyBtn);

        TextView delMeBtn = makeActionRow(ctx, "🗑️   Delete for Me", 0xFF3E2723);
        delMeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sheet.dismiss();
                deleteMessageFromDb(messages, false);
                int pos = holder.getAdapterPosition();
                if (pos >= 0 && pos < userMessagesList.size()) {
                    userMessagesList.remove(pos);
                    notifyItemRemoved(pos);
                }
                Toast.makeText(ctx, "🗑️ Deleted for You", Toast.LENGTH_SHORT).show();
            }
        });
        actions.addView(delMeBtn);

        TextView unsendBtn = makeActionRow(ctx, "🔥   Unsend for Everyone", 0xFFC62828);
        unsendBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sheet.dismiss();
                deleteMessageFromDb(messages, true);
                int pos = holder.getAdapterPosition();
                if (pos >= 0 && pos < userMessagesList.size()) {
                    userMessagesList.remove(pos);
                    notifyItemRemoved(pos);
                }
                Toast.makeText(ctx, "🔥 Unsent for Everyone!", Toast.LENGTH_SHORT).show();
            }
        });
        actions.addView(unsendBtn);

        root.addView(actions);
        sheet.setContentView(root);
        sheet.show();
    }

    private TextView makeActionRow(Context ctx, String label, int color) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(color);
        tv.setTextSize(15f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setBackgroundResource(R.drawable.royal_setting_card);
        tv.setPadding(32, 26, 32, 26);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 12);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void deleteMessageFromDb(Messages m, boolean forEveryone) {
        if (m == null || m.getMessageID() == null || m.getFrom() == null || m.getTo() == null) return;
        DatabaseReference db = FirebaseDatabase.getInstance().getReference().child("Messages");
        String myUid = SafeSessionHelper.getUid();
        if (forEveryone) {
            db.child(m.getFrom()).child(m.getTo()).child(m.getMessageID()).removeValue();
            db.child(m.getTo()).child(m.getFrom()).child(m.getMessageID()).removeValue();
        } else if (!myUid.isEmpty()) {
            String peer = myUid.equals(m.getFrom()) ? m.getTo() : m.getFrom();
            db.child(myUid).child(peer).child(m.getMessageID()).removeValue();
        }
    }

    private void loadImageIntoView(String payload, ImageView iv) {
        if (payload == null) return;
        try {
            if (payload.startsWith("BASE64:")) {
                byte[] bytes = Base64.decode(payload.substring(7), Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bmp != null) iv.setImageBitmap(bmp);
            } else {
                Picasso.get().load(payload).placeholder(R.drawable.app_brand_logo).into(iv);
            }
        } catch (Exception e) {
            iv.setImageResource(R.drawable.app_brand_logo);
        }
    }

    private void showFullScreenPhoto(Context ctx, String payload) {
        ImageView fullIv = new ImageView(ctx);
        fullIv.setAdjustViewBounds(true);
        fullIv.setPadding(20, 20, 20, 20);
        loadImageIntoView(payload, fullIv);
        new AlertDialog.Builder(ctx)
            .setTitle("🔐 Encrypted Photo Viewer")
            .setView(fullIv)
            .setPositiveButton("Close", null)
            .show();
    }

    @Override
    public int getItemCount() {
        return userMessagesList.size();
    }
}
