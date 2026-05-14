// Vision API Interface for AR Shopping Assistant
// Connects to version_1 backend on port 8000

export const API_BASE_URL = 'http://192.168.1.233:8000';

let conversationHistory = [];

/**
 * Retrieves the auth token from localStorage.
 * Throws an error if the user is not authenticated.
 */
const ensureAuth = () => {
    const token = localStorage.getItem('auth_token');
    if (!token) throw new Error("User not authenticated. Please log in.");
    return token;
};

/**
 * Capture frame from webcam video stream
 * @param {HTMLVideoElement} videoElement
 * @returns {string} base64 encoded image (JPEG, without data URI prefix)
 */
export const captureFrame = (videoElement) => {
    if (!videoElement || videoElement.videoWidth === 0) {
        console.error(">>> captureFrame: video not ready", {
            exists: !!videoElement,
            width: videoElement?.videoWidth,
            height: videoElement?.videoHeight,
            readyState: videoElement?.readyState
        });
        return null;
    }

    const canvas = document.createElement('canvas');
    canvas.width = videoElement.videoWidth;
    canvas.height = videoElement.videoHeight;

    const ctx = canvas.getContext('2d');
    ctx.translate(canvas.width, 0);
    ctx.scale(-1, 1);
    ctx.drawImage(videoElement, 0, 0, canvas.width, canvas.height);

    // Return base64 WITHOUT data URI prefix — backend expects raw base64
    // and prepends "data:image/jpeg;base64," itself (see api_mcp.py line 396)
    const dataUrl = canvas.toDataURL('image/jpeg', 0.8);
    const base64 = dataUrl.split(',')[1];

    console.log(`>>> captureFrame: captured ${canvas.width}x${canvas.height}, base64 length: ${base64.length}`);
    return base64;
};

/**
 * Send chat message (and optional image) to the backend
 * @param {string} sessionId Unique UUID (unused by backend, kept for future)
 * @param {string} message The speech transcript
 * @param {string} [imageData] Base64 image data (without data URI prefix)
 */
export const sendMessage = async (sessionId, message, imageData = null) => {
    try {
        const token = ensureAuth();

        const payload = {
            message: message,
            history: conversationHistory,
            conversation_id: null,  // Let backend create/manage
        };

        // Attach image_data if present (raw base64, no prefix)
        if (imageData) {
            payload.image_data = imageData;
        }

        console.log(">>> sendMessage: calling /chat with payload keys:", Object.keys(payload));
        console.log(">>> sendMessage: message:", message);
        console.log(">>> sendMessage: has image:", !!imageData);

        const response = await fetch(`${API_BASE_URL}/chat`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`,
            },
            body: JSON.stringify(payload),
        });

        if (!response.ok) {
            const errText = await response.text();
            console.error(`>>> sendMessage: API error ${response.status}:`, errText);
            throw new Error(`API error! status: ${response.status} - ${errText}`);
        }

        const data = await response.json();
        console.log(">>> sendMessage: got response:", data);

        // Update conversation history for future calls
        if (data.history) {
            conversationHistory = data.history;
        }

        // Normalize response format for App.jsx
        // Backend returns: { type, message, conversation_id, history, results, a2ui_content }
        return {
            response: data.message,
            ui: data.a2ui_content || null,
            results: data.results || null,
            conversationId: data.conversation_id,
        };

    } catch (error) {
        console.error(">>> sendMessage: Vision API Error:", error);
        throw error;
    }
};

/**
 * Triggers the backend sharing integration
 * @param {string} method "email" or "whatsapp"
 * @param {object} results rawResults object containing amazon and ebay arrays
 */
export const shareResults = async (method, results) => {
    try {
        const token = ensureAuth();
        const payload = { method, results };
        
        const response = await fetch(`${API_BASE_URL}/share`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`,
            },
            body: JSON.stringify(payload),
        });

        if (!response.ok) {
            const errText = await response.text();
            throw new Error(`Share API error: ${response.status} - ${errText}`);
        }

        return await response.json();
    } catch (error) {
        console.error(">>> shareResults Error:", error);
        throw error;
    }
};

/* --- Phase 3 Dashboard API Hooks --- */

export const getConversations = async () => {
    try {
        const token = ensureAuth();
        const response = await fetch(`${API_BASE_URL}/conversations`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        if (!response.ok) throw new Error("Failed to fetch conversations");
        return await response.json();
    } catch (err) {
        console.error(err);
        return [];
    }
};

export const getHistoryById = async (conversationId) => {
    try {
        const token = ensureAuth();
        const response = await fetch(`${API_BASE_URL}/conversations/${conversationId}`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        if (!response.ok) throw new Error("Failed to fetch history");
        return await response.json();
    } catch (err) {
        console.error(err);
        return null;
    }
}

export const getWishlist = async () => {
    try {
        const token = ensureAuth();
        const response = await fetch(`${API_BASE_URL}/wishlist`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        if (!response.ok) throw new Error("Failed to fetch wishlist");
        return await response.json();
    } catch (err) {
        console.error(err);
        return [];
    }
};

export const addToWishlist = async (item) => {
    try {
        const token = ensureAuth();
        const response = await fetch(`${API_BASE_URL}/wishlist`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify(item)
        });
        if (!response.ok) throw new Error("Failed to save item");
        return await response.json();
    } catch (err) {
        console.error(err);
        throw err;
    }
};

export const removeFromWishlist = async (itemId) => {
    try {
        const token = ensureAuth();
        const response = await fetch(`${API_BASE_URL}/wishlist/${itemId}`, {
            method: 'DELETE',
            headers: { 'Authorization': `Bearer ${token}` }
        });
        if (!response.ok) throw new Error("Failed to remove item");
        return await response.json();
    } catch (err) {
        console.error(err);
        throw err;
    }
};

export const getProfile = async () => {
    try {
        const token = ensureAuth();
        const response = await fetch(`${API_BASE_URL}/me`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        if (!response.ok) throw new Error("Failed to fetch profile");
        return await response.json();
    } catch (err) {
        console.error(err);
        return null;
    }
};

export const changePassword = async (currentPassword, newPassword) => {
    const token = ensureAuth();
    const response = await fetch(`${API_BASE_URL}/me/password`, {
        method: 'PUT',
        headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify({ current_password: currentPassword, new_password: newPassword })
    });
    const data = await response.json();
    if (!response.ok) throw new Error(data.detail || "Failed to change password");
    return data;
};

export const getProfileStats = async () => {
    try {
        const token = ensureAuth();
        const response = await fetch(`${API_BASE_URL}/me/stats`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        if (!response.ok) throw new Error("Failed to fetch stats");
        return await response.json();
    } catch (err) {
        console.error(err);
        return null;
    }
};

export const getPreferences = async () => {
    try {
        const token = ensureAuth();
        const response = await fetch(`${API_BASE_URL}/me/preferences`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        if (!response.ok) throw new Error("Failed to fetch preferences");
        return await response.json();
    } catch (err) {
        console.error(err);
        return null;
    }
};

export const updatePreferences = async (data) => {
    const token = ensureAuth();
    const response = await fetch(`${API_BASE_URL}/me/preferences`, {
        method: 'PUT',
        headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify(data)
    });
    const result = await response.json();
    if (!response.ok) throw new Error(result.detail || "Failed to update preferences");
    return result;
};
