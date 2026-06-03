package com.midnight.internet;

import android.app.Activity;
import android.graphics.Color;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class MainActivity extends Activity {
    private final List<Room> rooms = new ArrayList<>();
    private final List<Post> posts = new ArrayList<>();
    private LinearLayout roomRow;
    private RecyclerView feedRecyclerView;
    private PostAdapter postAdapter;
    private EditText confessionInput;
    private Spinner roomSpinner;
    private Spinner ttlSpinner;
    private TextView statusText;
    private TextView charCount;
    private TextView roomDescription;
    private Button previewButton;
    private Button soundButton;
    private boolean previewNight = true;
    private String activeRoomId = "melancholy";
    private AppDatabase db;
    private AmbientDrone drone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        db = AppDatabase.getInstance(this);
        
        initViews();
        seedRooms();
        loadPosts();
        setupListeners();
        renderAll();
    }

    private void initViews() {
        statusText = findViewById(R.id.statusText);
        soundButton = findViewById(R.id.soundButton);
        previewButton = findViewById(R.id.previewButton);
        roomRow = findViewById(R.id.roomRow);
        confessionInput = findViewById(R.id.confessionInput);
        roomSpinner = findViewById(R.id.roomSpinner);
        ttlSpinner = findViewById(R.id.ttlSpinner);
        charCount = findViewById(R.id.charCount);
        roomDescription = findViewById(R.id.roomDescription);
        feedRecyclerView = findViewById(R.id.feedRecyclerView);

        feedRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        postAdapter = new PostAdapter(new PostAdapter.OnMinutesLeftCalculator() {
            @Override
            public int calculate(Post post) {
                return minutesLeft(post);
            }

            @Override
            public int getRoomColor(String roomId) {
                return roomById(roomId).color;
            }
        });
        feedRecyclerView.setAdapter(postAdapter);

        confessionInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(240)});
        
        ArrayAdapter<String> roomAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, roomNames());
        roomAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        roomSpinner.setAdapter(roomAdapter);

        ArrayAdapter<String> ttlAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new String[]{"10 min", "30 min", "1 hour"});
        ttlAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        ttlSpinner.setAdapter(ttlAdapter);
    }

    private void setupListeners() {
        confessionInput.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                charCount.setText(String.format(Locale.US, "%d/240", s.length()));
            }
        });

        findViewById(R.id.postButton).setOnClickListener(v -> submitPost());
        previewButton.setOnClickListener(v -> {
            previewNight = !previewNight;
            renderAll();
        });
        soundButton.setOnClickListener(v -> toggleSound());
        roomSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                activeRoomId = rooms.get(position).id;
                renderAll();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void submitPost() {
        String text = confessionInput.getText().toString().trim();
        if (text.isEmpty() || !isNight()) {
            return;
        }

        int[] ttlMinutes = {10, 30, 60};
        int selected = Math.max(0, ttlSpinner.getSelectedItemPosition());
        long expiresAt = System.currentTimeMillis() + ttlMinutes[selected] * 60000L;
        
        Post post = new Post(UUID.randomUUID().toString(), activeRoomId, text, System.currentTimeMillis(), expiresAt);
        db.postDao().insert(post);
        posts.add(0, post);
        confessionInput.setText("");
        renderAll();
    }

    private void renderAll() {
        pruneExpired();
        Room room = roomById(activeRoomId);
        boolean open = isNight();
        statusText.setText(open ? "Live until dawn" : "Opens at 9:00 PM");
        previewButton.setText(previewNight ? "Real Time" : "Night Mode");
        roomDescription.setText(room.copy);
        
        confessionInput.setEnabled(open);
        roomSpinner.setEnabled(open);
        ttlSpinner.setEnabled(open);
        findViewById(R.id.postButton).setEnabled(open);
        
        renderRooms(open);
        renderFeed();
    }

    private void renderRooms(boolean open) {
        roomRow.removeAllViews();
        for (int i = 0; i < rooms.size(); i++) {
            Room room = rooms.get(i);
            MaterialButton button = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            button.setText(room.name + "\n" + room.vibe);
            button.setTextColor(room.id.equals(activeRoomId) ? Color.WHITE : 0xffcbd5e1);
            button.setAlpha(open ? 1f : 0.45f);
            button.setStrokeColor(android.content.res.ColorStateList.valueOf(room.id.equals(activeRoomId) ? 0xFF72F6FF : 0x22FFFFFF));
            button.setAllCaps(false);
            
            int index = i;
            button.setOnClickListener(v -> {
                activeRoomId = rooms.get(index).id;
                roomSpinner.setSelection(index);
                renderAll();
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(140), dp(60));
            params.rightMargin = dp(8);
            roomRow.addView(button, params);
        }
    }

    private void renderFeed() {
        List<Post> filtered = new ArrayList<>();
        for (Post post : posts) {
            if (post.roomId.equals(activeRoomId)) {
                filtered.add(post);
            }
        }
        postAdapter.setPosts(filtered);
    }

    private boolean isNight() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return previewNight || hour >= 21 || hour < 5;
    }

    private int minutesLeft(Post post) {
        return Math.max(0, (int) Math.ceil((post.expiresAt - System.currentTimeMillis()) / 60000.0));
    }

    private void pruneExpired() {
        long now = System.currentTimeMillis();
        db.postDao().deleteExpired(now);
        posts.clear();
        posts.addAll(db.postDao().getAll());
    }

    private void loadPosts() {
        posts.clear();
        posts.addAll(db.postDao().getAll());
        if (posts.isEmpty()) {
            long now = System.currentTimeMillis();
            Post p1 = new Post(UUID.randomUUID().toString(), "melancholy",
                    "I miss versions of people that probably only existed because I was lonely.",
                    now - 840000L, now + 42 * 60000L);
            Post p2 = new Post(UUID.randomUUID().toString(), "spiral",
                    "Every decision feels reversible until I actually make one.",
                    now - 1600000L, now + 18 * 60000L);
            Post p3 = new Post(UUID.randomUUID().toString(), "hope",
                    "Someone smiled at me today and the whole day became less hostile.",
                    now - 2200000L, now + 54 * 60000L);
            db.postDao().insert(p1);
            db.postDao().insert(p2);
            db.postDao().insert(p3);
            posts.add(p1);
            posts.add(p2);
            posts.add(p3);
        }
    }

    private void toggleSound() {
        if (drone == null) {
            drone = new AmbientDrone();
            drone.start();
            soundButton.setText("Mute");
        } else {
            drone.stop();
            drone = null;
            soundButton.setText("Music");
        }
    }

    private String[] roomNames() {
        String[] names = new String[rooms.size()];
        for (int i = 0; i < rooms.size(); i++) {
            names[i] = rooms.get(i).name;
        }
        return names;
    }

    private Room roomById(String id) {
        for (Room room : rooms) {
            if (room.id.equals(id)) {
                return room;
            }
        }
        return rooms.get(0);
    }

    private void seedRooms() {
        rooms.add(new Room("melancholy", "Neon Melancholy", "soft static", 0xff72f6ff,
                "Soft static for thoughts that glow a little too long."));
        rooms.add(new Room("spiral", "3AM Spiral", "overthinking", 0xffff5caf,
                "Fast signals for minds that refuse to power down."));
        rooms.add(new Room("hope", "Tiny Hope", "warm signal", 0xff8affc1,
                "Small bright posts from people staying awake with tomorrow."));
        rooms.add(new Room("void", "The Void", "quiet room", 0xffb794ff,
                "A low-light place for unsent sentences."));
        rooms.add(new Room("dreamlog", "Dreamlog", "surreal", 0xffffd166,
                "Fragments, symbols, strange weather inside the head."));
        rooms.add(new Room("afterglow", "Afterglow", "almost dawn", 0xffff8f70,
                "Last messages before the sky starts telling on everyone."));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static class Room {
        final String id;
        final String name;
        final String vibe;
        final int color;
        final String copy;

        Room(String id, String name, String vibe, int color, String copy) {
            this.id = id;
            this.name = name;
            this.vibe = vibe;
            this.color = color;
            this.copy = copy;
        }
    }

    private static abstract class SimpleTextWatcher implements android.text.TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override
        public void afterTextChanged(android.text.Editable s) {}
    }

    private static class AmbientDrone {
        private AudioTrack track;
        private Thread thread;
        private volatile boolean running;

        void start() {
            int sampleRate = 22050;
            int minBuffer = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT);
            track = new AudioTrack(AudioManager.STREAM_MUSIC, sampleRate, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, minBuffer, AudioTrack.MODE_STREAM);
            running = true;
            thread = new Thread(() -> {
                short[] buffer = new short[minBuffer / 2];
                double phaseA = 0;
                double phaseB = 0;
                track.play();
                while (running) {
                    for (int i = 0; i < buffer.length; i++) {
                        phaseA += 2 * Math.PI * 110 / sampleRate;
                        phaseB += 2 * Math.PI * 165 / sampleRate;
                        double value = Math.sin(phaseA) * 0.18 + Math.sin(phaseB) * 0.11;
                        buffer[i] = (short) (value * Short.MAX_VALUE);
                    }
                    track.write(buffer, 0, buffer.length);
                }
            });
            thread.start();
        }

        void stop() {
            running = false;
            if (track != null) {
                track.stop();
                track.release();
            }
        }
    }
}
