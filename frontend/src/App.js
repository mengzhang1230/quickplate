import { Layout, Typography } from "antd";
import { useState } from "react";
import FoodList from "./components/FoodList";
import LoginForm from "./components/LoginForm";
import MyCart from "./components/MyCart";
import SignupForm from "./components/SignupForm";

const { Header, Content } = Layout;
const { Title } = Typography;

function App() {
  const [authed, setAuthed] = useState(false);
//authed：代表“用户是否已登录”
  return (
    <Layout style={{ height: "100vh" }}>
      <Header>
        <div className="header" style={{ display: "flex", justifyContent: "space-between" }}>
          <Title
            level={2}
            style={{ color: "white", lineHeight: "inherit", marginBottom: 0 }}
          >
            Lai Food
          </Title>
          <div>{authed ? <MyCart /> : <SignupForm />}</div>
        </div>
      </Header>
      <Content
        style={{
          padding: "50px",
          maxHeight: "calc(100% - 64px)",
          overflowY: "auto",
        }}
      >
        {authed ? (
          <FoodList />
        ) : (
          <LoginForm onSuccess={() => setAuthed(true)} />
        )}
      </Content>
    </Layout>
  );
}

export default App;


// 这里是整个前端应用的大脑 它负责决定在什么时候、什么位置，给用户展示哪一个零件。 
//所有的功能模块虽然写在独立的文件里（比如 FoodList.js, LoginForm.js），
//但它们就像是乐高零件。如果你不在 App.js 里把它们拼起来，浏览器就完全不知道它们的存在 

// 浏览器（如 Chrome, Safari）唯一能直接听懂并执行的复杂逻辑语言就是 JavaScript。
//所有文件都以 .js 结尾，就像所有的中文书都叫 .txt 或 .doc 一样，它代表了文件的语种
