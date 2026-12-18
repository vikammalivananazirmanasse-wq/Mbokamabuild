FROM python:3.11-slim

ENV PYTHONUNBUFFERED=1
ENV OPENROUTER_API_KEY=""

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY alpha_brain_server.py .

EXPOSE 8000

CMD ["uvicorn", "alpha_brain_server:app", "--host", "0.0.0.0", "--port", "8000"]
