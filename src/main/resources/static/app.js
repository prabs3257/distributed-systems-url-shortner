// Tab switching logic
window.switchTab = (tabName) => {
    // Update buttons
    document.querySelectorAll('.tab-btn').forEach(btn => {
        btn.classList.remove('active');
        if (btn.textContent.toLowerCase().includes(tabName === 'shorten' ? 'shorten' : 'stats')) {
            btn.classList.add('active');
        }
    });

    // Update panels
    if (tabName === 'shorten') {
        document.getElementById('shortenPanel').classList.remove('hidden');
        document.getElementById('statsPanel').classList.add('hidden');
    } else {
        document.getElementById('shortenPanel').classList.add('hidden');
        document.getElementById('statsPanel').classList.remove('hidden');
    }

    // Hide results/errors
    document.getElementById('result').classList.add('hidden');
    document.getElementById('statsResult').classList.add('hidden');
    document.getElementById('error').classList.add('hidden');
};

document.getElementById('shortenForm').addEventListener('submit', async (e) => {
    e.preventDefault();

    const url = document.getElementById('url').value;
    const customAlias = document.getElementById('customAlias').value;

    const resultDiv = document.getElementById('result');
    const errorDiv = document.getElementById('error');
    const submitBtn = document.getElementById('submitBtn');
    const btnText = submitBtn.querySelector('.btn-text');
    const btnLoader = submitBtn.querySelector('.btn-loader');

    // Hide previous results
    resultDiv.classList.add('hidden');
    errorDiv.classList.add('hidden');

    // Show loading state
    submitBtn.disabled = true;
    btnText.classList.add('hidden');
    btnLoader.classList.remove('hidden');

    try {
        const response = await fetch('/api/shorten', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify({
                url: url,
                customAlias: customAlias || null
            })
        });

        if (!response.ok) {
            const errorData = await response.json();
            throw new Error(errorData.message || errorData.error || 'Failed to shorten URL');
        }

        const data = await response.json();

        // Display result
        document.getElementById('shortUrl').value = data.shortUrl;
        document.getElementById('clicks').textContent = `${data.clickCount || 0} clicks`;
        resultDiv.classList.remove('hidden');

        // Clear form
        document.getElementById('url').value = '';
        document.getElementById('customAlias').value = '';

    } catch (error) {
        errorDiv.textContent = '❌ Error: ' + error.message;
        errorDiv.classList.remove('hidden');
    } finally {
        // Reset button state
        submitBtn.disabled = false;
        btnText.classList.remove('hidden');
        btnLoader.classList.add('hidden');
    }
});

document.getElementById('statsForm').addEventListener('submit', async (e) => {
    e.preventDefault();

    const shortCode = document.getElementById('statsShortCode').value;
    const resultDiv = document.getElementById('statsResult');
    const errorDiv = document.getElementById('error');
    const submitBtn = document.getElementById('statsBtn');
    const btnText = submitBtn.querySelector('.btn-text');
    const btnLoader = submitBtn.querySelector('.btn-loader');

    // Hide previous results
    resultDiv.classList.add('hidden');
    errorDiv.classList.add('hidden');

    // Show loading state
    submitBtn.disabled = true;
    btnText.classList.add('hidden');
    btnLoader.classList.remove('hidden');

    try {
        const response = await fetch(`/api/stats/${shortCode}`);

        if (!response.ok) {
            if (response.status === 404) throw new Error('Short code not found');
            throw new Error('Failed to fetch stats');
        }

        const data = await response.json();

        // Display stats
        document.getElementById('statClicks').textContent = data.clickCount;
        document.getElementById('statCreated').textContent = new Date(data.createdAt).toLocaleDateString();

        const originalUrlLink = document.getElementById('statOriginalUrl');
        originalUrlLink.href = data.originalUrl;
        originalUrlLink.textContent = data.originalUrl;

        resultDiv.classList.remove('hidden');

    } catch (error) {
        errorDiv.textContent = '❌ Error: ' + error.message;
        errorDiv.classList.remove('hidden');
    } finally {
        // Reset button state
        submitBtn.disabled = false;
        btnText.classList.remove('hidden');
        btnLoader.classList.add('hidden');
    }
});

function copyToClipboard() {
    const shortUrlInput = document.getElementById('shortUrl');
    shortUrlInput.select();
    shortUrlInput.setSelectionRange(0, 99999); // For mobile devices

    // Modern clipboard API
    navigator.clipboard.writeText(shortUrlInput.value).then(() => {
        // Visual feedback
        const btn = event.target;
        const originalText = btn.textContent;
        btn.textContent = '✓ Copied!';
        btn.classList.add('copied');

        setTimeout(() => {
            btn.textContent = originalText;
            btn.classList.remove('copied');
        }, 2000);
    }).catch(() => {
        // Fallback for older browsers
        document.execCommand('copy');
        const btn = event.target;
        btn.textContent = '✓ Copied!';
        setTimeout(() => {
            btn.textContent = 'Copy';
        }, 2000);
    });
}
