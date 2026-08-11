# Gradle Sync Troubleshooting Guide

## If Android Studio Shows Errors During First Sync:

### Error 1: "Unable to find method 'module()'" - SOLVED ✅
**What I fixed:**
- Removed `allprojects` block
- Created proper Gradle wrapper
- Set Gradle version to 8.0.2

**This error should NOT appear anymore.**

---

### Error 2: "gradle-wrapper.jar not found"

**This is NORMAL on first open!**

Android Studio will automatically download it. Just wait.

If it doesn't auto-download after 2 minutes:
```bash
cd "D:\Soni\Soni Important Documents\project_face recognition\FaceAttendanceApp"
gradlew wrapper
```

---

### Error 3: "Connection timeout" / "Failed to download"

**Cause:** Network issues downloading Gradle/dependencies

**Solutions:**
1. Check internet connection
2. Try again: File → Sync Project with Gradle Files
3. Use Android Studio with VPN if needed
4. Configure proxy: File → Settings → Appearance & Behavior → System Settings → HTTP Proxy

---

### Error 4: "Android SDK not found"

**Solution:**
1. File → Project Structure → SDK Location
2. Click "Android SDK location"
3. Browse to SDK (usually: `C:\Users\[YourName]\AppData\Local\Android\Sdk`)
4. If not installed: Click "Download Android SDK"
5. Apply → OK

---

### Error 5: "Gradle sync failed: Read timed out"

**Cause:** Large downloads taking too long

**Solution:**
1. Edit `gradle.properties`
2. Add these lines:
   ```properties
   org.gradle.daemon=true
   org.gradle.parallel=true
   org.gradle.configureondemand=true
   org.gradle.jvmargs=-Xmx4096m -XX:MaxPermSize=512m -XX:+HeapDumpOnOutOfMemoryError -Dfile.encoding=UTF-8
   ```
3. Retry sync

---

### Error 6: "Plugin [id: 'com.google.gms.google-services'] not found"

**Cause:** Google Services plugin can't find google-services.json

**This is EXPECTED!** The placeholder google-services.json is intentional.

**Solutions:**
- Ignore for now, will fix when we setup Firebase
- Or temporarily comment out in `app/build.gradle`:
  ```gradle
  // id 'com.google.gms.google-services'
  ```

---

### Error 7: "Unsupported class file major version 65"

**Cause:** JDK version mismatch

**Solution:**
1. File → Project Structure → SDK Location
2. Set "Gradle JDK" to: "Embedded JDK (17)"
3. Apply → OK

---

### Error 8: "Duplicate class found"

**Rare but possible**

**Solution:**
1. Build → Clean Project
2. Build → Rebuild Project
3. File → Invalidate Caches / Restart

---

## Manual Gradle Sync Command (if GUI fails):

```bash
cd "D:\Soni\Soni Important Documents\project_face recognition\FaceAttendanceApp"
gradlew clean
gradlew build --stacktrace
```

---

## Nuclear Option: Complete Reset

If nothing works after 30 minutes:

1. Close Android Studio
2. Delete these folders:
   ```
   .gradle
   .idea
   build
   app/build
   ```
3. Delete `local.properties`
4. Reopen project in Android Studio
5. Let it reinitialize everything

---

## Expected First Sync Time:

| Connection Speed | Time |
|-----------------|------|
| Fast Internet (>10 Mbps) | 5-7 minutes |
| Medium (5-10 Mbps) | 8-12 minutes |
| Slow (<5 Mbps) | 15-20 minutes |

**Be patient! First sync always takes time.**

---

## How to Know Sync Succeeded:

✅ Bottom bar: "Gradle sync finished in X seconds"
✅ No red errors in Build tab
✅ Project structure fully visible in Project panel
✅ Can see all `.kt` and `.java` files
✅ "Build" menu options are enabled

---

## Contact Info:

If you're stuck after trying all solutions:
1. Take a screenshot of the error
2. Share the "Build" tab output
3. Share the error from "Event Log" (bottom right)
4. I'll help debug!

---

**Remember:** First sync is ALWAYS slow. Don't panic! ☕
