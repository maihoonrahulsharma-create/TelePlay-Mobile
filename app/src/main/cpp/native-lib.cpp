#include <jni.h>
#include <cstdlib>
#include <cstring>
#include <cstdio>
#include <string>
#include <vector>
#include <pthread.h>
#include <unistd.h>
#include <android/log.h>
#include "node.h"

namespace {
int pipe_stdout[2];
int pipe_stderr[2];
pthread_t thread_stdout;
pthread_t thread_stderr;
FILE *boot_log_file = nullptr;
pthread_mutex_t log_mutex = PTHREAD_MUTEX_INITIALIZER;
const char *ADBTAG = "TELEPLAY-NODE";

void write_boot_log(const char *level, const char *msg) {
    pthread_mutex_lock(&log_mutex);
    if (boot_log_file) {
        fprintf(boot_log_file, "[%s] %s\n", level, msg);
        fflush(boot_log_file);
    }
    pthread_mutex_unlock(&log_mutex);
}

void *thread_stderr_func(void *) {
    ssize_t redirect_size;
    char buf[2048];
    while ((redirect_size = read(pipe_stderr[0], buf, sizeof(buf) - 1)) > 0) {
        if (buf[redirect_size - 1] == '\n') --redirect_size;
        buf[redirect_size] = 0;
        __android_log_write(ANDROID_LOG_ERROR, ADBTAG, buf);
        write_boot_log("ERR", buf);
    }
    return nullptr;
}

void *thread_stdout_func(void *) {
    ssize_t redirect_size;
    char buf[2048];
    while ((redirect_size = read(pipe_stdout[0], buf, sizeof(buf) - 1)) > 0) {
        if (buf[redirect_size - 1] == '\n') --redirect_size;
        buf[redirect_size] = 0;
        __android_log_write(ANDROID_LOG_INFO, ADBTAG, buf);
        write_boot_log("OUT", buf);
    }
    return nullptr;
}

int start_redirecting_stdout_stderr(const std::string &log_path) {
    pthread_mutex_lock(&log_mutex);
    if (!boot_log_file && !log_path.empty()) {
        boot_log_file = fopen(log_path.c_str(), "a");
    }
    pthread_mutex_unlock(&log_mutex);

    setvbuf(stdout, nullptr, _IONBF, 0);
    if (pipe(pipe_stdout) != 0) return -1;
    dup2(pipe_stdout[1], STDOUT_FILENO);

    setvbuf(stderr, nullptr, _IONBF, 0);
    if (pipe(pipe_stderr) != 0) return -1;
    dup2(pipe_stderr[1], STDERR_FILENO);

    if (pthread_create(&thread_stdout, nullptr, thread_stdout_func, nullptr) != 0) return -1;
    pthread_detach(thread_stdout);

    if (pthread_create(&thread_stderr, nullptr, thread_stderr_func, nullptr) != 0) return -1;
    pthread_detach(thread_stderr);

    return 0;
}

std::string to_std_string(JNIEnv *env, jstring jstr) {
    if (!jstr) return "";
    const char *utf = env->GetStringUTFChars(jstr, nullptr);
    std::string out = utf ? utf : "";
    if (utf) env->ReleaseStringUTFChars(jstr, utf);
    return out;
}
} // namespace

extern "C" jint JNICALL
Java_com_teleplay_app_NodeEngine_startNodeWithArguments(
        JNIEnv *env,
        jobject /* this */,
        jobjectArray arguments,
        jstring jDataDir,
        jstring jCacheDir,
        jstring jNodeModulesDir) {

    const std::string data_dir = to_std_string(env, jDataDir);
    const std::string cache_dir = to_std_string(env, jCacheDir);
    const std::string node_modules_dir = to_std_string(env, jNodeModulesDir);

    if (!data_dir.empty()) {
        setenv("HOME", data_dir.c_str(), 1);
        chdir(data_dir.c_str());
    }
    if (!cache_dir.empty()) {
        setenv("TMPDIR", cache_dir.c_str(), 1);
        setenv("TMP", cache_dir.c_str(), 1);
    }
    if (!node_modules_dir.empty()) {
        setenv("NODE_PATH", node_modules_dir.c_str(), 1);
    }

    const std::string log_path = data_dir.empty() ? "" : (data_dir + "/node-boot.log");
    if (start_redirecting_stdout_stderr(log_path) == -1) {
        __android_log_write(ANDROID_LOG_ERROR, ADBTAG, "Couldn't redirect stdout/stderr.");
    }
    write_boot_log("JNI", "Starting node::Start()...");

    const jsize argument_count = env->GetArrayLength(arguments);
    if (argument_count <= 0) {
        write_boot_log("JNI", "No arguments supplied");
        return -1;
    }

    std::vector<std::string> arg_strings;
    arg_strings.reserve(argument_count);
    size_t total_bytes = 0;

    for (jsize i = 0; i < argument_count; i++) {
        auto jstr = static_cast<jstring>(env->GetObjectArrayElement(arguments, i));
        arg_strings.push_back(to_std_string(env, jstr));
        if (jstr) env->DeleteLocalRef(jstr);
        total_bytes += arg_strings.back().size() + 1;
    }

    // libuv requires argv strings packed in contiguous memory, null-terminated vector
    char *args_buffer = static_cast<char *>(calloc(total_bytes, sizeof(char)));
    if (!args_buffer) return -1;

    std::vector<char *> argv(argument_count + 1, nullptr);
    char *cursor = args_buffer;
    for (jsize i = 0; i < argument_count; i++) {
        const std::string &s = arg_strings[i];
        memcpy(cursor, s.c_str(), s.size() + 1);
        argv[i] = cursor;
        cursor += s.size() + 1;
    }

    const int result = node::Start(argument_count, argv.data());
    write_boot_log("JNI", ("node::Start returned " + std::to_string(result)).c_str());
    free(args_buffer);
    return static_cast<jint>(result);
}
