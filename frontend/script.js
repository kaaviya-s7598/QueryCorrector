const API_BASE_URL = 'http://localhost:8080/api';

const elements = {
    queryInput: document.getElementById('queryInput'),
    queryType: document.getElementById('queryType'),
    checkQueryBtn: document.getElementById('checkQueryBtn'),
    clearBtn: document.getElementById('clearBtn'),
    copyBtn: document.getElementById('copyBtn'),
    resultsSection: document.getElementById('resultsSection'),
    loadingIndicator: document.getElementById('loadingIndicator'),
    statusBadge: document.getElementById('statusBadge'),
    errorMessageBox: document.getElementById('errorMessageBox'),
    errorMessage: document.getElementById('errorMessage'),
    errorLineBox: document.getElementById('errorLineBox'),
    errorLine: document.getElementById('errorLine'),
    correctedQueryBox: document.getElementById('correctedQueryBox'),
    correctedQuery: document.getElementById('correctedQuery'),
    toast: document.getElementById('toast')
};

document.addEventListener('DOMContentLoaded', function() {
    elements.checkQueryBtn.addEventListener('click', handleCheckQuery);
    elements.clearBtn.addEventListener('click', handleClear);
    elements.copyBtn.addEventListener('click', handleCopy);
    
    elements.queryInput.addEventListener('keydown', function(e) {
        if (e.ctrlKey && e.key === 'Enter') {
            handleCheckQuery();
        }
    });
    
    console.log('✅ QueryCorrector initialized successfully');
});

async function handleCheckQuery() {
    const query = elements.queryInput.value.trim();
    const queryType = elements.queryType.value;
    
    if (!query) {
        showToast('⚠️ Please enter a query', 'warning');
        elements.queryInput.focus();
        return;
    }
    
    showLoading(true);
    hideResults();
    
    try {
        const response = await fetch(`${API_BASE_URL}/check-query`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                queryType: queryType,
                query: query
            })
        });
        
        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }
        
        const result = await response.json();
        displayResults(result);
        
    } catch (error) {
        console.error('Error checking query:', error);
        showToast('❌ Error connecting to server. Make sure the backend is running on port 8080.', 'error');
        
        showResults();
        elements.statusBadge.className = 'status-badge error';
        elements.statusBadge.textContent = '❌ Connection Error';
        
        elements.errorMessageBox.style.display = 'block';
        elements.errorMessage.textContent = 
            `Failed to connect to the backend server.\n\n` +
            `Please ensure:\n` +
            `• The Spring Boot backend is running on http://localhost:8080\n` +
            `• No firewall is blocking the connection\n` +
            `• CORS is properly configured\n\n` +
            `Error details: ${error.message}`;
        
        elements.errorLineBox.style.display = 'none';
        elements.correctedQueryBox.style.display = 'none';
        
    } finally {
        showLoading(false);
    }
}

function displayResults(result) {
    showResults();
    
    if (result.hasError) {
        elements.statusBadge.className = 'status-badge error';
        elements.statusBadge.textContent = '❌ Syntax Error Detected';
    } else {
        elements.statusBadge.className = 'status-badge success';
        elements.statusBadge.textContent = '✅ Query is Valid';
    }
    
    if (result.hasError && result.errorMessage) {
        elements.errorMessageBox.style.display = 'block';
        elements.errorMessage.textContent = result.errorMessage;
    } else {
        elements.errorMessageBox.style.display = 'none';
    }
    
    if (result.hasError && result.errorLine && result.errorLine !== 'N/A') {
        elements.errorLineBox.style.display = 'block';
        elements.errorLine.textContent = result.errorLine;
    } else {
        elements.errorLineBox.style.display = 'none';
    }
    
    if (result.correctedQuery) {
        elements.correctedQueryBox.style.display = 'block';
        elements.correctedQuery.textContent = result.correctedQuery;
    } else {
        elements.correctedQueryBox.style.display = 'none';
    }
    
    elements.resultsSection.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

function handleClear() {
    elements.queryInput.value = '';
    hideResults();
    elements.queryInput.focus();
    showToast('🧹 Cleared', 'success');
}

async function handleCopy() {
    const correctedText = elements.correctedQuery.textContent;
    
    if (!correctedText) {
        showToast('⚠️ No query to copy', 'warning');
        return;
    }
    
    try {
        await navigator.clipboard.writeText(correctedText);
        showToast('📋 Copied to clipboard!', 'success');
        
        const originalText = elements.copyBtn.innerHTML;
        elements.copyBtn.innerHTML = '<span class="btn-icon">✓</span> Copied!';
        elements.copyBtn.style.background = 'var(--success-color)';
        
        setTimeout(() => {
            elements.copyBtn.innerHTML = originalText;
            elements.copyBtn.style.background = '';
        }, 2000);
        
    } catch (error) {
        console.error('Failed to copy:', error);
        showToast('❌ Failed to copy', 'error');
    }
}

function showLoading(show) {
    elements.loadingIndicator.style.display = show ? 'block' : 'none';
    elements.checkQueryBtn.disabled = show;
    
    if (show) {
        elements.checkQueryBtn.textContent = 'Checking...';
    } else {
        elements.checkQueryBtn.innerHTML = '<span class="btn-icon">✓</span> Check Query';
    }
}

function showResults() {
    elements.resultsSection.style.display = 'block';
}

function hideResults() {
    elements.resultsSection.style.display = 'none';
}

function showToast(message, type = 'info') {
    elements.toast.textContent = message;
    elements.toast.className = 'toast show';
    
    setTimeout(() => {
        elements.toast.className = 'toast';
    }, 3000);
}

function loadExample(query, type) {
    elements.queryInput.value = query;
    elements.queryType.value = type;
    
    elements.queryInput.scrollIntoView({ behavior: 'smooth', block: 'center' });
    elements.queryInput.focus();
    
    showToast('📝 Example loaded! Click "Check Query" to validate.', 'success');
}

window.loadExample = loadExample;

async function checkApiHealth() {
    try {
        const response = await fetch(`${API_BASE_URL}/health`);
        if (response.ok) {
            console.log('✅ Backend API is running');
        }
    } catch (error) {
        console.warn('⚠️ Backend API is not reachable. Make sure to start the Spring Boot application.');
    }
}

checkApiHealth();