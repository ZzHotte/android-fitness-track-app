# **Application Name:** How to Find Your Grandma

## **Project Introduction**

**Description:**  
This app is primarily designed for elderly individuals who may easily get lost and for those who wish to stay fit, enabling families to monitor their status in real time. Built with Kotlin for Android, it uses Firebase Authentication for secure user sign-in and Google Maps for live route tracking. Firestore enables data sharing among multiple users, synchronizing routes in real time. Key features include recording and visualizing walking paths, calculating calories burned, capturing photos, and managing user information by combining camera, GPS, and accelerometer sensors. This app helps families ensure the safety and health of their elderly loved ones.

**Development Tools:** Android Studio  
**Development Language:** Kotlin  

**Main Dependency and Gradle Versions:**
- Gradle: 8.9
- Kotlin: 1.9.0
- Google Services: 4.42  
*Other dependency versions can be found in `libs.version.toml`.*

**Developer Team:**
- [Wenqi Zhang](https://github.com/ZzHotte)
- [Xinyi Zhang](https://github.com/TXyZ2021)
- [Yuanjian Yao](https://github.com/KeanYao)
- [Yujie Tan](https://github.com/ivany-tan)
- [Zixiao Yu](https://github.com/zixiaoy1)

## **Mobile Phone Sensors Used and Their Functions**

1. **GPS**: Obtains the user’s geographic location and records movement trajectory in real time.
2. **Camera**: Allows users to check in and record photos of the scenery during exercise.
3. **Accelerometer**: Detects sudden changes in acceleration. If acceleration exceeds a certain threshold, it is considered a fall, and an alert is triggered to request help.

## **Open APIs Used**

1. **[Weatherbit](https://www.weatherbit.io/)**: Provides weather conditions based on the user’s current geographic location.
2. **[Rapid-deezer](https://rapidapi.com/deezerdevs/api/deezer-1/playground/53aa5087e4b0b60946a2f5ea)**: Allows users to play and switch music during exercise.
3. **[Firebase,Firestore](https://firebase.google.com/)**: Provides login information verification for users, Stores user information in the cloud and enables data sharing.

## **Main Features**

1. **Track Recording**: Records the user’s movement track and uploads it to the cloud.
2. **Music Playback During Exercise**: Allows users to play and switch music during exercise.
3. **Photo Check-In**: Users can take photos with the camera while recording their track. The photos are uploaded to the cloud, and a marker is displayed at the location where the photo was taken.
4. **Weather Check**: Allows users to view real-time local weather.
5. **View Historical Data**: Users can view previous exercise records, including movement tracks, check-in photos, and exercise details (calories, distance).
6. **Account Connectivity**: Users can connect with other users (e.g., family members). In the profile interface, members can be added, enabling family members to monitor the user’s movement track in real time and locate their position.
7. **Fall Alert**: If the app detects a sudden, severe change in acceleration, it triggers an alarm to request help.

---

## **Deployment and Usage Notes**

1. **Firebase and Firestore Configuration**:  
   Users may need to use their own Firebase and Firestore, requiring them to update the `current_key` in the `app/google-services.json` file.

2. **Weather API Key**:  
   Users may need to use their own Weather API, which requires updating the `key` in `java/com/example/gmapdemo/helpers/Constants.kt`.

3. **Deezer API Key**:  
   Users may need to use their own Deezer API, requiring an update to the `headers-key` in `java/com/example/gmapdemo/retrofit/DeezerApiService.kt`.

4. **Weather API Limitations**:  
   The current Weather API supports only 50 requests per day, and the weather information is based on the nearest weather station, which may not correspond to the user’s exact location.

5. **Screen Switching Restriction During Track Recording**:  
   When users record their track on the Home screen, they should avoid switching screens, as this will cause the recording and uploading to stop. This restriction is intended to prevent potential issues that may arise if the app state becomes inconsistent.

```plaintext
com.example.gmapdemo/
│
├── adapter/                    # Contains multiple adapter classes for providing   data display for RecyclerView
│
├── bean/                       # Stores data model classes, which are used to represent the main data structures in the application - Data model classes for music player, path tracking, weather API motion recording, and user information.
│
├── helpers/                    # Help define the weather api 
│
├── retrofit/                   # Network request - api configuration, include weather and music function
│
├── ui/                         # UI for each main screens - home, weather, record, profile, member and link(on profile screen)
│
├── utils/                      # The utils package provides foundational support for preference management and media playback: For example, controlling music playback and managing user information
│
└── viewmodel/                  # The viewmodel folder holds classes that manage data and business logic for the UI, ensuring data persistence across configuration changes - weather function
│
└── Activities                  # user login, register, and main functions.
```
