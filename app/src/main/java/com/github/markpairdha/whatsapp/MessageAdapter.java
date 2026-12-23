package com.github.markpairdha.whatsapp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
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
            senderMessageText = itemView.findViewById(R.id.sender_messsage_text);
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
        String messageSenderId = (mAuth.getCurrentUser() != null) ? mAuth.getCurrentUser().getUid() : "";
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

        // Reset all views cleanly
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
                        DatabaseReference db = FirebaseDatabase.getInstance().getReference().child("Messages");
                        if (messages.getMessageID() != null) {
                            db.child(messages.getFrom()).child(messages.getTo()).child(messages.getMessageID()).removeValue();
                            db.child(messages.getTo()).child(messages.getFrom()).child(messages.getMessageID()).removeValue();
                        }
                    }
                });
            } else {
                loadImageIntoView(payload, targetImg);
                targetImg.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        showFullScreenPhoto(ctx, payload);
                    }
                });
            }
        } else {
            final String plain = CryptoHelper.decrypt(messages.getMessage(), messages.getFrom(), messages.getTo());
            final String timeStr = messages.getTime() + " - " + messages.getDate();

            if (fromUserID.equals(messageSenderId)) {
                holder.senderMessageText.setVisibility(View.VISIBLE);
                holder.senderMessageText.setBackground(ThemeManagerHelper.makeBubbleDrawable(sCol, true));
                holder.senderMessageText.setTextColor(Color.BLACK);
                holder.senderMessageText.setText(plain + "\n\n" + timeStr);
            } else {
                holder.receiverProfileImage.setVisibility(View.VISIBLE);
                holder.receiverMessageText.setVisibility(View.VISIBLE);
                holder.receiverMessageText.setBackground(ThemeManagerHelper.makeBubbleDrawable(rCol, false));
                holder.receiverMessageText.setTextColor(tCol);
                holder.receiverMessageText.setText(plain + "\n\n" + timeStr);

                holder.receiverMessageText.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        final String[] opts = {"❤️", "🔥", "👑", "😂", "👍", "↩️ Quote Reply"};
                        new AlertDialog.Builder(ctx)
                            .setTitle("React or Reply")
                            .setItems(opts, new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    if (which == 5 && ctx instanceof Activity) {
                                        EditText inp = ((Activity) ctx).findViewById(R.id.input_message);
                                        if (inp != null) {
                                            String sq = plain.length() > 26 ? plain.substring(0, 26) + "..." : plain;
                                            inp.setText("↩️ [" + sq + "]\n➔ ");
                                            inp.setSelection(inp.getText().length());
                                        }
                                    } else if (which < 5) {
                                        holder.receiverMessageText.setText(plain + "   " + opts[which] + "\n\n" + timeStr);
                                    }
                                }
                            }).show();
                        return true;
                    }
                });
            }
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
