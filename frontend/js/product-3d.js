/* Xem mô hình 3D của sản phẩm bằng Three.js, chỉ nạp khi khách bấm nút Xem 3D */
import * as THREE from "three";
import { GLTFLoader } from "three/addons/loaders/GLTFLoader.js";
import { OrbitControls } from "three/addons/controls/OrbitControls.js";
import { RoomEnvironment } from "three/addons/environments/RoomEnvironment.js";

/** Hiện mô hình trong container. Trả về hàm để tắt và giải phóng bộ nhớ. */
export async function show3d(container, modelUrl) {
  const model = (await new GLTFLoader().loadAsync(modelUrl)).scene;

  const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
  renderer.setPixelRatio(Math.min(devicePixelRatio, 2));
  container.append(renderer.domElement);

  const scene = new THREE.Scene();
  const environment = new THREE.PMREMGenerator(renderer).fromScene(new RoomEnvironment(), .04).texture;
  scene.environment = environment;
  scene.add(model);

  // Đưa tâm mô hình về gốc tọa độ, đặt camera đủ xa để thấy cả mô hình
  const box = new THREE.Box3().setFromObject(model);
  model.position.sub(box.getCenter(new THREE.Vector3()));
  const radius = box.getSize(new THREE.Vector3()).length() / 2;
  const camera = new THREE.PerspectiveCamera(35, 1, radius / 50, radius * 20);
  camera.position.set(1, .6, 1.6).normalize().multiplyScalar(radius * 3.6);

  const controls = new OrbitControls(camera, renderer.domElement);
  controls.enableDamping = true;
  controls.enablePan = false;
  controls.minDistance = radius * 1.5;
  controls.maxDistance = radius * 7;

  function resize() {
    const { clientWidth, clientHeight } = container;
    renderer.setSize(clientWidth, clientHeight);
    camera.aspect = clientWidth / clientHeight;
    camera.updateProjectionMatrix();
  }
  resize();
  const observer = new ResizeObserver(resize);
  observer.observe(container);

  renderer.setAnimationLoop(() => {
    controls.update();
    renderer.render(scene, camera);
  });

  return () => {
    renderer.setAnimationLoop(null);
    observer.disconnect();
    controls.dispose();
    scene.traverse(object => {
      if (!object.isMesh) return;
      object.geometry.dispose();
      [object.material].flat().forEach(material => {
        Object.values(material).forEach(value => { if (value?.isTexture) value.dispose(); });
        material.dispose();
      });
    });
    environment.dispose();
    renderer.dispose();
    renderer.domElement.remove();
  };
}
