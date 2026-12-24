//! Virus scan, type and size checks, EPUB and PDF inspection, LCP protection
//!
//! Consumes its RabbitMQ jobs (defined in `contracts/proto/`) once the job handlers are written. For now it only serves the probes Kubernetes uses.

use axum::{Router, http::StatusCode, routing::get};

/// The HTTP routes: liveness at `/healthz`, readiness at `/readyz`.
pub fn router() -> Router {
    Router::new()
        .route("/healthz", get(|| async { StatusCode::OK }))
        .route("/readyz", get(|| async { StatusCode::OK }))
}

#[cfg(test)]
mod tests {
    use super::router;
    use axum::{body::Body, http::Request, http::StatusCode};
    use tower::ServiceExt;

    #[tokio::test]
    async fn answers_liveness_and_readiness() {
        for path in ["/healthz", "/readyz"] {
            let response = router()
                .oneshot(Request::get(path).body(Body::empty()).unwrap())
                .await
                .unwrap();
            assert_eq!(response.status(), StatusCode::OK, "{path}");
        }
    }
}
