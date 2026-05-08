package com.karaokeflow.core.common.constant

object AppConstants {

    const val LYRIC_LEAD_MS = 0L
    const val LYRIC_MIN_DURATION_MS = 200L
    const val POSITION_POLL_INTERVAL_MS = 50L

    const val ML_THREAD_NAME = "ml-inference"
    const val MAX_AUDIO_CHUNK_DURATION_MS = 30_000L

    const val STEM_SEPARATION_SAMPLE_RATE = 44_100
    const val WHISPER_SAMPLE_RATE = 16_000

    const val NOTIFICATION_CHANNEL_PROCESSING = "karaoke_processing"
    const val NOTIFICATION_ID_PROCESSING = 1001

    const val WORKMANAGER_TAG_PROCESSING = "karaoke_processing"
    const val WORKMANAGER_TAG_JOB_PREFIX = "jobId:"
    const val WORKMANAGER_UNIQUE_WORK_PREFIX = "processing_"

    const val WORKER_KEY_SONG_ID = "song_id"
    const val WORKER_KEY_JOB_ID = "job_id"
    const val WORKER_KEY_DECODED_WAV_PATH = "decoded_wav_path"
    const val WORKER_KEY_WHISPER_WAV_PATH = "whisper_wav_path"
    const val WORKER_KEY_VOCAL_PATH = "vocal_path"
    const val WORKER_KEY_INSTRUMENTAL_PATH = "instrumental_path"
    const val WORKER_KEY_TRANSCRIPTION_JSON_PATH = "transcription_json_path"
    const val WORKER_KEY_ALIGNED_LYRICS_JSON_PATH = "aligned_lyrics_json_path"
    const val WORKER_KEY_LRC_FILE_PATH = "lrc_file_path"
    const val WORKER_KEY_ERROR_CODE = "error_code"

    const val ASSETS_MODELS_DIR = "models"
    const val MODEL_STEM_SEPARATOR = "stem_separator_2stem_int8.tflite"
    const val MODEL_TRANSCRIBER = "whisper_tiny_int8.tflite"

    const val MAX_WORKER_RETRIES = 3
    const val WORKER_VERSION = 1

    const val STORAGE_STEM_DIR = "stems"
    const val STORAGE_LRC_DIR = "lyrics"
    const val STORAGE_DECODED_DIR = "decoded"
}
