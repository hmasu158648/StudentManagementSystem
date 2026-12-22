output "ec2_public_ip" {
  description = "EC2のIPアドレス（作り直しや再起動のたびに変わる）"
  value       = aws_instance.main.public_ip
}

output "app_url" {
  description = "動作確認用のURL"
  value       = "http://${aws_instance.main.public_ip}:8080/studentList"
}

output "rds_endpoint" {
  description = "RDSの接続先（EC2には自動で設定される）"
  value       = aws_db_instance.main.address
}

output "ssh_command" {
  description = "EC2に接続するコマンド"
  value       = "ssh -i $HOME/.ssh/java-course-key.pem ec2-user@${aws_instance.main.public_ip}"
}

output "deploy_commands" {
  description = "PCからアプリを配置して起動するコマンド（リポジトリの直下で、上から順に実行する）"
  value = [
    ".\\gradlew.bat bootJar",
    "scp -i $HOME/.ssh/java-course-key.pem build/libs/StudentManagementSystem-0.0.1-SNAPSHOT.jar ec2-user@${aws_instance.main.public_ip}:/home/ec2-user/StudentManagement.jar",
    "ssh -i $HOME/.ssh/java-course-key.pem ec2-user@${aws_instance.main.public_ip} sudo systemctl restart StudentManagement",
  ]
}
