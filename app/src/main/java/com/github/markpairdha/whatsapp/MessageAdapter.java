package com.github.markpairdha.whatsapp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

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

            final String payload = messages.getMessage();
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
                    showDeletePhotoDialog(ctx, messages, isMine);
                    return true;
                }
            });
        } else {
            final String plain = CryptoHelper.decrypt(messages.getMessage(), messages.getFrom(), messages.getTo());
            final String timeStr = messages.getTime() + " - " + messages.getDate();
            final boolean isMine = fromUserID.equals(messageSenderId);
            final TextView activeBubble = isMine ? holder.senderMessageText : holder.receiverMessageText;

            if (!isMine) holder.receiverProfileImage.setVisibility(View.VISIBLE);
            activeBubble.setVisibility(View.VISIBLE);
            activeBubble.setBackground(ThemeManagerHelper.makeBubbleDrawable(isMine ? sCol : rCol, isMine));
            activeBubble.setTextColor(isMine ? Color.BLACK : tCol);
            activeBubble.setText(plain + "\n\n" + timeStr);

            activeBubble.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    final String[] opts = {
                        "❤️ Love", "🔥 Fire", "👑 Crown", "😂 Haha", "👍 Like", "😮 Wow", "🙏 Namaste",
                        "↩️ Quote Reply",
                        "🗑️ Delete for Me",
                        "🔥 Unsend for Everyone"
                    };
                    new AlertDialog.Builder(ctx)
                        .setTitle("Message Actions & Reactions")
                        .setItems(opts, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                if (which <= 6) {
                                    String emoji = opts[which].substring(0, 2).trim();
                                    activeBubble.setText(plain + "   " + emoji + "\n\n" + timeStr);
                                    HapticHelper.tick(ctx);
                                } else if (which == 7 && ctx instanceof Activity) {
                                    EditText inp = ((Activity) ctx).findViewById(R.id.input_message);
                                    if (inp != null) {
                                        String sq = plain.length() > 26 ? plain.substring(0, 26) + "..." : plain;
                                        inp.setText("↩️ [" + sq + "]\n➔ ");
                                        inp.setSelection(inp.getText().length());
                                    }
                                } else if (which == 8) {
                                    deleteMessageFromDb(messages, false);
                                    int pos = holder.getAdapterPosition();
                                    if (pos >= 0 && pos < userMessagesList.size()) {
                                        userMessagesList.remove(pos);
                                        notifyItemRemoved(pos);
                                    }
                                    Toast.makeText(ctx, "🗑️ Deleted for You", Toast.LENGTH_SHORT).show();
                                } else if (which == 9) {
                                    deleteMessageFromDb(messages, true);
                                    int pos = holder.getAdapterPosition();
                                    if (pos >= 0 && pos < userMessagesList.size()) {
                                        userMessagesList.remove(pos);
                                        notifyItemRemoved(pos);
                                    }
                                    Toast.makeText(ctx, "🔥 Unsent for Everyone!", Toast.LENGTH_SHORT).show();
                                }
                            }
                        }).show();
                    return true;
                }
            });
        }
    }

    private void showDeletePhotoDialog(final Context ctx, final Messages m, final boolean isMine) {
        CharSequence[] opts = isMine ? new CharSequence[]{"🗑️ Delete for Me", "🔥 Unsend for Everyone"} : new CharSequence[]{"🗑️ Delete for Me"};
        new AlertDialog.Builder(ctx)
            .setTitle("Photo Options")
            .setItems(opts, new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    deleteMessageFromDb(m, w == 1);
                    Toast.makeText(ctx, w == 1 ? "🔥 Photo Unsent!" : "🗑️ Photo Deleted", Toast.LENGTH_SHORT).show();
                }
            }).show();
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
