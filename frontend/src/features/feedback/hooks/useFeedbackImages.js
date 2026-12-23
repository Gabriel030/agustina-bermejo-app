import { useRef, useState } from 'react';
import { FeedbackImageError, prepareFeedbackImages } from '@/lib/feedbackImages';
import { feedbackImageErrorMessage } from '../lib/feedbackImageMessages';

function totalBytesOf(images) {
  return images.reduce((total, image) => total + image.size, 0);
}

export function useFeedbackImages(limits) {
  const [images, setImages] = useState([]);
  const [error, setError] = useState(null);
  const lastImageId = useRef(0);

  async function addImage(file) {
    if (images.length >= limits.maxImages) {
      setError(feedbackImageErrorMessage('TOO_MANY_IMAGES', limits));
      return false;
    }
    try {
      const [preparedFile] = await prepareFeedbackImages([file], limits);
      if (totalBytesOf(images) + preparedFile.size > limits.maxTotalBytes) throw new FeedbackImageError('TOTAL_TOO_LARGE');
      lastImageId.current += 1;
      const image = { id: lastImageId.current, name: file.name, size: preparedFile.size, file: preparedFile };
      setImages((current) => [...current, image]);
      setError(null);
      return true;
    } catch (failure) {
      setError(feedbackImageErrorMessage(failure.code, limits));
      return false;
    }
  }

  function removeImage(imageId) {
    setImages((current) => current.filter((image) => image.id !== imageId));
    setError(null);
  }

  function clearImages() {
    setImages([]);
    setError(null);
  }

  return {
    images,
    error,
    canAddImage: images.length < limits.maxImages,
    imageFiles: images.map((image) => image.file),
    addImage,
    removeImage,
    clearImages,
  };
}
