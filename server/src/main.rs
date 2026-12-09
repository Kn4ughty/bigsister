#[rocket::main]
async fn main() {
    let _ = server::rocket(8000).await.launch().await;
}
