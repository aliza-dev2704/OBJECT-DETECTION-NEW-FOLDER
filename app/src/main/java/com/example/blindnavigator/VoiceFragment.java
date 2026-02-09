package com.example.blindnavigator;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.Locale;

public class VoiceFragment extends Fragment {

    private static final int AUDIO_PERMISSION_CODE = 200;

    private SpeechRecognizer speechRecognizer;
    private TextToSpeech textToSpeech;
    private TextView statusText;
    private ProgressBar listeningIndicator;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_voice, container, false);

        statusText = view.findViewById(R.id.statusText);
        listeningIndicator = view.findViewById(R.id.listeningIndicator);

        textToSpeech = new TextToSpeech(requireContext(), status -> {
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech.setLanguage(Locale.getDefault());
                speak("Voice commands are ready. Say GPS, Object, or Emergency.");
                statusText.setText("Voice commands are ready.");
            }
        });

        if (ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {

            initSpeechRecognizer();

        } else {
            requestPermissions(
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    AUDIO_PERMISSION_CODE
            );
        }

        return view;
    }

    private void initSpeechRecognizer() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(requireContext());

        speechRecognizer.setRecognitionListener(new RecognitionListener() {

            @Override
            public void onReadyForSpeech(Bundle params) {
                statusText.setText("Listening...");
                listeningIndicator.setVisibility(View.VISIBLE);
            }

            @Override
            public void onBeginningOfSpeech() {
                statusText.setText("Speak now...");
            }

            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}

            @Override
            public void onEndOfSpeech() {
                listeningIndicator.setVisibility(View.INVISIBLE);
            }

            @Override
            public void onError(int error) {
                statusText.setText("Listening again...");
                restartListening();
            }

            @Override
            public void onResults(Bundle results) {
                ArrayList<String> matches =
                        results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);

                if (matches != null && !matches.isEmpty()) {
                    String command = matches.get(0).toLowerCase().trim();
                    statusText.setText("You said: " + command);
                    handleCommand(command);
                }
                restartListening();
            }

            @Override public void onPartialResults(Bundle partialResults) {}
            @Override public void onEvent(int eventType, Bundle params) {}
        });

        startListening();
    }

    private void startListening() {
        if (speechRecognizer == null) return;

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());

        speechRecognizer.startListening(intent);
    }

    private void restartListening() {
        statusText.postDelayed(this::startListening, 600);
    }

    private void stopListening() {
        if (speechRecognizer != null) {
            speechRecognizer.cancel();
        }
    }

    private void handleCommand(String command) {
        MainActivity mainActivity = (MainActivity) requireActivity();

        if (command.contains("gps")) {
            speak("Opening GPS page.");
            stopListening();
            mainActivity.loadFragment(new GpsFragment());

        } else if (command.contains("object")) {
            speak("Opening Object Detection page.");
            stopListening();
            mainActivity.loadFragment(new ObjectFragment());

        } else if (command.contains("emergency")) {
            speak("Opening Emergency page.");
            stopListening();
            mainActivity.loadFragment(new EmergencyFragment());

        } else {
            speak("Sorry, I did not understand.");
            Toast.makeText(requireContext(),
                    "Command not recognized: " + command,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void speak(String message) {
        if (textToSpeech != null) {
            textToSpeech.speak(message,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    null);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {

        if (requestCode == AUDIO_PERMISSION_CODE &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {

            initSpeechRecognizer();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopListening();

        if (speechRecognizer != null) speechRecognizer.destroy();
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }
    }
}
