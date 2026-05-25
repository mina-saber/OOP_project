import cv2
import math
import numpy as np
import socket
import json
import time
import sys
import os

# --- Parse mode from command line ---
MODE = "admin"
for i, arg in enumerate(sys.argv):
    if arg == "--mode" and i + 1 < len(sys.argv):
        MODE = sys.argv[i + 1]

print(f"Starting ASKAR Vision in [{MODE}] mode...")

# --- Resolve model paths (same folder as this script) ---
SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
FACE_MODEL = os.path.join(SCRIPT_DIR, "blaze_face_short_range.tflite")
POSE_MODEL = os.path.join(SCRIPT_DIR, "pose_landmarker_lite.task")

# --- MediaPipe Tasks API ---
from mediapipe.tasks import python as mp_python
from mediapipe.tasks.python import vision as mp_vision
import mediapipe as mp

# Create Face Detector (used for COUNTING people — much better at multi-person)
face_base_options = mp_python.BaseOptions(model_asset_path=FACE_MODEL)
face_options = mp_vision.FaceDetectorOptions(
    base_options=face_base_options,
    min_detection_confidence=0.4
)
face_detector = mp_vision.FaceDetector.create_from_options(face_options)

# Create Pose Landmarker (used for SIZE estimation via shoulder width)
pose_base_options = mp_python.BaseOptions(model_asset_path=POSE_MODEL)
pose_options = mp_vision.PoseLandmarkerOptions(
    base_options=pose_base_options,
    min_pose_detection_confidence=0.5,
    num_poses=10
)
pose_landmarker = mp_vision.PoseLandmarker.create_from_options(pose_options)

# --- Socket (admin mode only) ---
HOST = '127.0.0.1'
PORT = 9090
java_socket = None

if MODE == "admin":
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
        s.settimeout(3)
        s.connect((HOST, PORT))
        s.settimeout(None)
        java_socket = s
        print("Connected to Java Server on port", PORT)
    except Exception as e:
        print("Could not connect to Java Server:", e)

# --- Camera ---
cap = cv2.VideoCapture(0)
if not cap.isOpened():
    print("ERROR: Cannot open camera!")
    sys.exit(1)

heatmap_overlay = None
last_send_time = time.time()

WINDOW_TITLE = "ASKAR - Customer Size Scanner" if MODE == "cashier" else "ASKAR - Visitor Tracker & Heatmap"
print(f"Camera opened. Press Q to quit, R to reset heatmap.")

while cap.isOpened():
    success, frame = cap.read()
    if not success:
        break

    if heatmap_overlay is None:
        heatmap_overlay = np.zeros((frame.shape[0], frame.shape[1]), dtype=np.float32)

    ih, iw, _ = frame.shape

    # Convert to MediaPipe Image
    rgb_frame = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)
    mp_image = mp.Image(image_format=mp.ImageFormat.SRGB, data=rgb_frame)

    # ===============================================
    # 1) FACE DETECTION — for accurate visitor COUNT
    # ===============================================
    face_result = face_detector.detect(mp_image)
    visitor_count = len(face_result.detections)

    # Draw face boxes & heatmap points (admin mode)
    for detection in face_result.detections:
        bbox = detection.bounding_box
        x, y, w, h = bbox.origin_x, bbox.origin_y, bbox.width, bbox.height
        center_x = x + w // 2
        center_y = y + h // 2

        if MODE == "admin":
            # Heatmap from face center
            cv2.circle(heatmap_overlay, (center_x, center_y), 50, (1), -1)
            # Draw rectangle around face
            cv2.rectangle(frame, (x, y), (x + w, y + h), (0, 255, 150), 2)
            cv2.putText(frame, "Visitor", (x, y - 10),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.5, (0, 255, 255), 2)

    # ===============================================
    # 2) POSE LANDMARKER — for SIZE estimation
    # ===============================================
    recommended_size = "N/A"
    shoulder_dist = 0.0

    pose_result = pose_landmarker.detect(mp_image)

    if pose_result.pose_landmarks and len(pose_result.pose_landmarks) > 0:
        # If pose detected more people than faces, use the higher count
        pose_count = len(pose_result.pose_landmarks)
        if pose_count > visitor_count:
            visitor_count = pose_count

        # Process each detected body
        for idx, landmarks in enumerate(pose_result.pose_landmarks):
            left_sh = landmarks[11]
            right_sh = landmarks[12]

            # Body center (between shoulders)
            cx = int(((left_sh.x + right_sh.x) / 2) * iw)
            cy = int(((left_sh.y + right_sh.y) / 2) * ih)

            # Shoulder distance for size
            dist = math.sqrt((left_sh.x - right_sh.x) ** 2 + (left_sh.y - right_sh.y) ** 2)

            if dist < 0.12:
                size = "XS"
            elif dist < 0.15:
                size = "S"
            elif dist < 0.20:
                size = "M"
            elif dist < 0.25:
                size = "L"
            else:
                size = "XL"

            # Keep last computed size for display / socket
            shoulder_dist = dist
            recommended_size = size

            if MODE == "admin":
                # Additional heatmap from body position
                cv2.circle(heatmap_overlay, (cx, cy), 50, (0.5), -1)
                cv2.putText(frame, f"Body #{idx+1}", (cx - 30, cy - 30),
                            cv2.FONT_HERSHEY_SIMPLEX, 0.5, (0, 200, 255), 2)

            elif MODE == "cashier":
                # Draw shoulder line
                lx, ly = int(left_sh.x * iw), int(left_sh.y * ih)
                rx, ry = int(right_sh.x * iw), int(right_sh.y * ih)
                cv2.line(frame, (lx, ly), (rx, ry), (0, 255, 0), 3)
                cv2.circle(frame, (lx, ly), 8, (255, 0, 0), -1)
                cv2.circle(frame, (rx, ry), 8, (255, 0, 0), -1)
                cv2.putText(frame, f"Size: {size}", (cx - 30, cy + 30),
                            cv2.FONT_HERSHEY_SIMPLEX, 0.7, (0, 255, 0), 2)

    # ===== CASHIER MODE OVERLAY =====
    if MODE == "cashier":
        overlay = frame.copy()
        cv2.rectangle(overlay, (0, 0), (iw, 110), (20, 20, 40), -1)
        frame = cv2.addWeighted(overlay, 0.7, frame, 0.3, 0)

        cv2.putText(frame, "ASKAR - Size Scanner", (15, 30),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.8, (0, 255, 200), 2)

        size_color = (0, 255, 0) if recommended_size != "N/A" else (100, 100, 100)
        cv2.putText(frame, f"Recommended Size: {recommended_size}", (15, 65),
                    cv2.FONT_HERSHEY_SIMPLEX, 1.0, size_color, 2)

        cv2.putText(frame, f"Shoulder Width: {shoulder_dist:.3f}", (15, 95),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.6, (180, 180, 180), 1)

    # ===== ADMIN MODE OVERLAY =====
    elif MODE == "admin":
        # Heatmap blend
        heatmap_blur = cv2.GaussianBlur(heatmap_overlay, (31, 31), 0)
        heatmap_norm = cv2.normalize(heatmap_blur, None, 0, 255, cv2.NORM_MINMAX, dtype=cv2.CV_8U)
        heatmap_color = cv2.applyColorMap(heatmap_norm, cv2.COLORMAP_JET)
        frame = cv2.addWeighted(frame, 0.7, heatmap_color, 0.3, 0)

        # Info bar
        overlay = frame.copy()
        cv2.rectangle(overlay, (0, 0), (iw, 80), (20, 20, 40), -1)
        frame = cv2.addWeighted(overlay, 0.7, frame, 0.3, 0)

        cv2.putText(frame, "ASKAR - Visitor Tracker", (15, 30),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.8, (0, 255, 200), 2)
        cv2.putText(frame, f"Visitors Detected: {visitor_count}", (15, 65),
                    cv2.FONT_HERSHEY_SIMPLEX, 1.0, (0, 200, 255), 2)

        # Send data to Java
        if time.time() - last_send_time > 1.0:
            if java_socket:
                data = {
                    "type": "AI_REPORT",
                    "visitors": visitor_count,
                    "size": recommended_size,
                    "gender": "Male"
                }
                try:
                    message = json.dumps(data) + "\n"
                    java_socket.sendall(message.encode('utf-8'))
                except Exception as e:
                    print("Connection to Java lost:", e)
                    java_socket = None
            last_send_time = time.time()

    cv2.imshow(WINDOW_TITLE, frame)

    key = cv2.waitKey(1) & 0xFF
    if key == ord('r'):
        heatmap_overlay = np.zeros((frame.shape[0], frame.shape[1]), dtype=np.float32)
    elif key == ord('q'):
        break

cap.release()
if java_socket:
    java_socket.close()
face_detector.close()
pose_landmarker.close()
cv2.destroyAllWindows()
print("Camera closed.")
