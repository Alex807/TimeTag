// Canvas-based image cropping used by the gallery uploader. react-easy-crop hands us the crop rectangle
// in the source image's natural pixels; we draw just that rectangle onto a canvas and export a JPEG File.
// Standardizing every gallery photo to one 16:9 shape at upload is how the display frame can then use a
// plain object-cover with no visible crop and no letterbox bars (the approach Fresha's marketplace uses).

const MAX_WIDTH = 1920; // cap the long edge so uploads stay reasonably sized

function loadImage(url) {
  return new Promise((resolve, reject) => {
    const img = new Image();
    img.addEventListener("load", () => resolve(img));
    img.addEventListener("error", (e) => reject(e));
    img.src = url;
  });
}

/**
 * Crops the image at `src` (an object URL) to the given pixel rectangle and returns a JPEG File.
 * @param {string} src object URL of the original image
 * @param {{x:number,y:number,width:number,height:number}} cropPixels crop rect in the image's natural pixels
 * @param {string} fileName name for the resulting File
 * @returns {Promise<File>}
 */
export async function cropToFile(src, cropPixels, fileName = "gallery.jpg") {
  const image = await loadImage(src);

  const scale = Math.min(1, MAX_WIDTH / cropPixels.width);
  const canvas = document.createElement("canvas");
  canvas.width = Math.round(cropPixels.width * scale);
  canvas.height = Math.round(cropPixels.height * scale);

  const ctx = canvas.getContext("2d");
  ctx.drawImage(
    image,
    cropPixels.x,
    cropPixels.y,
    cropPixels.width,
    cropPixels.height,
    0,
    0,
    canvas.width,
    canvas.height
  );

  const blob = await new Promise((resolve) => canvas.toBlob(resolve, "image/jpeg", 0.9));
  if (!blob) throw new Error("Could not crop image");
  return new File([blob], fileName, { type: "image/jpeg" });
}
