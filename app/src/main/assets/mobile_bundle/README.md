# raw2gaze Android Mobile Bundle

This bundle contains the current Android runtime model:

- `efe_mobile_v2_fp32.onnx`
- Input shape: `1 x 3 x 240 x 320`
- Runtime inputs: `face_img`, `resized_camera_matrix`, `screen_transformation`, `inv_screen_transformation`
- Runtime outputs: `pred_origin_3d`, `pred_gaze_vector`, `pred_pog_screen`, `ray_valid`

The previous QAT/QDQ INT8 candidate is intentionally not included because its gaze point accuracy gate failed. Smoke vectors are kept for local model sanity checks.
