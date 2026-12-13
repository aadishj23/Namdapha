// Vercel rejects request bodies over 4.5 MB; stay below that to leave room for the other form fields.
const MAX_UPLOAD_BYTES = 4_000_000;
const MAX_DIMENSION = 2560;
const JPEG_QUALITY = 0.85;

/** An image problem whose message can be shown to the user as is. */
export class ImageError extends Error {}

const loadImage = (url: string) =>
  new Promise<HTMLImageElement>((resolve, reject) => {
    const image = new Image();
    image.onload = () => resolve(image);
    image.onerror = () =>
      reject(new ImageError("This image is over 4 MB and can't be resized. Please use a JPG or PNG, or a smaller file."));
    image.src = url;
  });

const toJpeg = (image: HTMLImageElement, maxDimension: number) => {
  const scale = Math.min(1, maxDimension / Math.max(image.naturalWidth, image.naturalHeight));
  const canvas = document.createElement("canvas");
  canvas.width = Math.max(1, Math.round(image.naturalWidth * scale));
  canvas.height = Math.max(1, Math.round(image.naturalHeight * scale));

  const context = canvas.getContext("2d");
  if (!context) return Promise.resolve(null);
  // JPEG has no transparency, so transparent areas would otherwise turn black
  context.fillStyle = "#fff";
  context.fillRect(0, 0, canvas.width, canvas.height);
  context.drawImage(image, 0, 0, canvas.width, canvas.height);

  return new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, "image/jpeg", JPEG_QUALITY));
};

/** Returns small files untouched and re-encodes larger images as a JPEG that fits the upload limit. */
export const compressImage = async (file: File): Promise<File> => {
  if (file.size <= MAX_UPLOAD_BYTES) return file;

  const url = URL.createObjectURL(file);
  try {
    const image = await loadImage(url);
    for (let dimension = MAX_DIMENSION; dimension >= 640; dimension /= 2) {
      const blob = await toJpeg(image, dimension);
      if (blob && blob.size <= MAX_UPLOAD_BYTES) {
        return new File([blob], file.name.replace(/\.[^.]+$/, "") + ".jpg", { type: "image/jpeg" });
      }
    }
    throw new ImageError("This image couldn't be made small enough to upload. Please choose a smaller one.");
  } finally {
    URL.revokeObjectURL(url);
  }
};
